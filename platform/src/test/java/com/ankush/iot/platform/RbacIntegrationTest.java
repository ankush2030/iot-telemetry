package com.ankush.iot.platform;

import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.bootstrap.admin.password=AdminPass123!")
@AutoConfigureMockMvc
class RbacIntegrationTest {

    private static final String PLATFORM_ADMIN_EMAIL = "admin@iot.local";
    private static final String PLATFORM_ADMIN_PASSWORD = "AdminPass123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String platformAdminToken;

    @BeforeEach
    void setUp() throws Exception {
        List<AppUser> orgUsers = appUserRepository.findAll().stream()
                .filter(u -> u.getUserType() == UserType.ORG)
                .toList();
        appUserRepository.deleteAll(orgUsers);
        roleRepository.deleteAll();
        organizationRepository.deleteAll();

        AppUser admin = appUserRepository.findByEmail(PLATFORM_ADMIN_EMAIL).orElseThrow();
        admin.setPasswordHash(passwordEncoder.encode(PLATFORM_ADMIN_PASSWORD));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setMustChangePassword(false);
        appUserRepository.save(admin);

        platformAdminToken = loginAndGetToken(PLATFORM_ADMIN_EMAIL, PLATFORM_ADMIN_PASSWORD);
    }

    @Test
    void permissionEnumMatchesSeededPermissionTableExactly() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT code, feature, description FROM permission"
        );

        Map<String, Permission> enumByCode = Arrays.stream(Permission.values())
                .collect(Collectors.toMap(Permission::name, Function.identity()));

        assertThat(rows).hasSize(enumByCode.size());
        for (Map<String, Object> row : rows) {
            String code = (String) row.get("code");
            String feature = (String) row.get("feature");
            String description = (String) row.get("description");

            Permission permission = enumByCode.get(code);
            assertThat(permission).as("Permission enum constant for code %s", code).isNotNull();
            assertThat(permission.getFeature()).isEqualTo(Feature.valueOf(feature));
            assertThat(permission.getDescription()).isEqualTo(description);
        }
    }

    @Test
    void onboardingCreates3Roles_andOrgAdminTokenReflectsCorePlusEntitlementsOnly() throws Exception {
        onboardOrg("acme", "Acme Corp", "[\"ASSETS\", \"TELEMETRY\", \"DASHBOARD\"]", "admin@acme.com");
        String acmeAdminToken = loginAndGetToken("admin@acme.com", "Temp@1234");

        Jwt decoded = jwtDecoder.decode(acmeAdminToken);
        List<String> authorities = decoded.getClaimAsStringList("authorities");
        assertThat(authorities).containsExactlyInAnyOrder(
                "USERS_READ",
                "USERS_MANAGE",
                "ROLES_READ",
                "ROLES_MANAGE",
                "ASSETS_READ",
                "ASSETS_WRITE",
                "DEVICE_CREDENTIALS_MANAGE",
                "TELEMETRY_READ",
                "DASHBOARD_VIEW"
        );
        assertThat(authorities).noneMatch(a -> a.startsWith("ALERT"));

        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + acmeAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Org Admin", "Operator", "Viewer")))
                .andExpect(jsonPath("$[?(@.name=='Org Admin')].userCount").value(1))
                .andExpect(jsonPath("$[?(@.name=='Org Admin')].system").value(true));

        mockMvc.perform(get("/api/v1/permissions")
                        .header("Authorization", "Bearer " + acmeAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[*].code", containsInAnyOrder(
                        "USERS_READ",
                        "USERS_MANAGE",
                        "ROLES_READ",
                        "ROLES_MANAGE",
                        "ASSETS_READ",
                        "ASSETS_WRITE",
                        "DEVICE_CREDENTIALS_MANAGE",
                        "TELEMETRY_READ",
                        "DASHBOARD_VIEW"
                )));
    }

    @Test
    void orgAdminCreatesCustomRoleAndViewerUser_andViewerGets403OnUserCreate() throws Exception {
        onboardOrg("acme", "Acme Corp", "[\"ASSETS\", \"TELEMETRY\", \"DASHBOARD\"]", "admin@acme.com");
        String acmeAdminToken = loginAndGetToken("admin@acme.com", "Temp@1234");

        // Unentitled permission (ALERT_RULES_READ when ALERTING is not entitled) -> 400
        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alert Watcher",
                                  "description": "Invalid feature",
                                  "permissions": ["ALERT_RULES_READ"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Create custom role -> 201
        MvcResult customRoleResult = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Field Engineer",
                                  "description": "Manage assets and view telemetry",
                                  "permissions": ["ASSETS_READ", "ASSETS_WRITE", "TELEMETRY_READ"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Field Engineer"))
                .andExpect(jsonPath("$.system").value(false))
                .andExpect(jsonPath("$.userCount").value(0))
                .andReturn();
        long customRoleId = jsonMapper.readTree(customRoleResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate role name in same org -> 409
        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "field engineer",
                                  "description": "Duplicate",
                                  "permissions": ["ASSETS_READ"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Find system Viewer role id
        long viewerRoleId = findRoleIdByName(acmeAdminToken, "Viewer");

        // Create Viewer user -> 201
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "viewer@acme.com",
                                  "fullName": "Acme Viewer",
                                  "roleId": %d,
                                  "temporaryPassword": "ViewerPass@1"
                                }
                                """.formatted(viewerRoleId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("viewer@acme.com"))
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andExpect(jsonPath("$.role.id").value(viewerRoleId))
                .andExpect(jsonPath("$.role.name").value("Viewer"));

        String viewerToken = loginAndGetToken("viewer@acme.com", "ViewerPass@1");
        Jwt viewerJwt = jwtDecoder.decode(viewerToken);
        assertThat(viewerJwt.getClaimAsStringList("authorities"))
                .containsExactlyInAnyOrder("ASSETS_READ", "TELEMETRY_READ", "DASHBOARD_VIEW");

        // Viewer calling POST /api/v1/users -> 403
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "another@acme.com",
                                  "fullName": "Another User",
                                  "roleId": %d,
                                  "temporaryPassword": "Password@123"
                                }
                                """.formatted(customRoleId)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void tenantIsolation_orgAAdminCannotReadOrUseOrgBRolesOrUsers() throws Exception {
        onboardOrg("org_a", "Org A", "[\"ASSETS\"]", "admin@orga.com");
        onboardOrg("org_b", "Org B", "[\"ASSETS\"]", "admin@orgb.com");

        String orgAToken = loginAndGetToken("admin@orga.com", "Temp@1234");
        String orgBToken = loginAndGetToken("admin@orgb.com", "Temp@1234");

        long orgBRoleId = findRoleIdByName(orgBToken, "Viewer");
        MvcResult orgBUsersResult = mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + orgBToken))
                .andExpect(status().isOk())
                .andReturn();
        long orgBUserId = jsonMapper.readTree(orgBUsersResult.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        mockMvc.perform(get("/api/v1/roles/{id}", orgBRoleId)
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/users/{id}", orgBUserId)
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isNotFound());

        // Assigning Org B's role to a user in Org A -> 404
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "cross@orga.com",
                                  "fullName": "Cross Tenant",
                                  "roleId": %d,
                                  "temporaryPassword": "Password@123"
                                }
                                """.formatted(orgBRoleId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void lockoutGuards_andRoleProtectionRules() throws Exception {
        JsonNode onboardJson = onboardOrg("acme", "Acme Corp", "[\"ASSETS\", \"ALERTING\"]", "admin@acme.com");
        long orgAdminUserId = onboardJson.get("admin").get("id").asLong();
        String acmeAdminToken = loginAndGetToken("admin@acme.com", "Temp@1234");

        long orgAdminRoleId = findRoleIdByName(acmeAdminToken, "Org Admin");
        long viewerRoleId = findRoleIdByName(acmeAdminToken, "Viewer");

        // Cannot disable yourself -> 400
        mockMvc.perform(patch("/api/v1/users/{id}/status", orgAdminUserId)
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DISABLED" }
                                """))
                .andExpect(status().isBadRequest());

        // Cannot change your own role -> 400
        mockMvc.perform(put("/api/v1/users/{id}", orgAdminUserId)
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Acme Admin",
                                  "roleId": %d
                                }
                                """.formatted(viewerRoleId)))
                .andExpect(status().isBadRequest());

        // Create a custom User Manager role and a user with it to test last-Org-Admin guard
        MvcResult userMgrRoleRes = mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "User Manager",
                                  "description": "Can manage users",
                                  "permissions": ["USERS_READ", "USERS_MANAGE"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long userMgrRoleId = jsonMapper.readTree(userMgrRoleRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult userMgrRes = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "usermgr@acme.com",
                                  "fullName": "User Manager",
                                  "roleId": %d,
                                  "temporaryPassword": "ManagerPass@1"
                                }
                                """.formatted(userMgrRoleId)))
                .andExpect(status().isCreated())
                .andReturn();
        long userMgrId = jsonMapper.readTree(userMgrRes.getResponse().getContentAsString()).get("id").asLong();
        String userMgrToken = loginAndGetToken("usermgr@acme.com", "ManagerPass@1");

        // Cannot disable the sole active Org Admin -> 400
        mockMvc.perform(patch("/api/v1/users/{id}/status", orgAdminUserId)
                        .header("Authorization", "Bearer " + userMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DISABLED" }
                                """))
                .andExpect(status().isBadRequest());

        // Cannot move the sole active Org Admin off Org Admin role -> 400
        mockMvc.perform(put("/api/v1/users/{id}", orgAdminUserId)
                        .header("Authorization", "Bearer " + userMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Acme Admin",
                                  "roleId": %d
                                }
                                """.formatted(viewerRoleId)))
                .andExpect(status().isBadRequest());

        // Deleting a role currently assigned to a user -> 409
        mockMvc.perform(delete("/api/v1/roles/{id}", userMgrRoleId)
                        .header("Authorization", "Bearer " + acmeAdminToken))
                .andExpect(status().isConflict());

        // Reassign user to Viewer, then delete the custom role -> 204
        mockMvc.perform(put("/api/v1/users/{id}", userMgrId)
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "User Manager",
                                  "roleId": %d
                                }
                                """.formatted(viewerRoleId)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/roles/{id}", userMgrRoleId)
                        .header("Authorization", "Bearer " + acmeAdminToken))
                .andExpect(status().isNoContent());

        // Editing or deleting a system role -> 400
        mockMvc.perform(put("/api/v1/roles/{id}", orgAdminRoleId)
                        .header("Authorization", "Bearer " + acmeAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Hacked Admin",
                                  "description": "Nope",
                                  "permissions": ["USERS_READ"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/roles/{id}", orgAdminRoleId)
                        .header("Authorization", "Bearer " + acmeAdminToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void platformAdminCallingOrgEndpoints_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/permissions")
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    private JsonNode onboardOrg(String key, String name, String entitlementsJson, String adminEmail) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "%s",
                                  "name": "%s",
                                  "deviceLimit": 100,
                                  "alertRuleLimit": 50,
                                  "entitlements": %s,
                                  "admin": {
                                    "email": "%s",
                                    "fullName": "Org Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """.formatted(key, name, entitlementsJson, adminEmail)))
                .andExpect(status().isCreated())
                .andReturn();

        return jsonMapper.readTree(result.getResponse().getContentAsString());
    }

    private long findRoleIdByName(String token, String roleName) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode roles = jsonMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode role : roles) {
            if (roleName.equals(role.get("name").asString())) {
                return role.get("id").asLong();
            }
        }
        throw new AssertionError("Role not found: " + roleName);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return jsonMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asString();
    }
}
