package com.ankush.iot.platform;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import com.ankush.iot.platform.identity.security.CurrentUser;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.bootstrap.admin.password=AdminPass123!")
@AutoConfigureMockMvc
class OrganizationIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@iot.local";
    private static final String ADMIN_PASSWORD = "AdminPass123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private CurrentUser currentUser;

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
        SecurityContextHolder.clearContext();

        List<AppUser> orgUsers = appUserRepository.findAll().stream()
                .filter(u -> u.getUserType() == UserType.ORG)
                .toList();
        appUserRepository.deleteAll(orgUsers);
        roleRepository.deleteAll();
        organizationRepository.deleteAll();

        AppUser admin = appUserRepository.findByEmail(ADMIN_EMAIL).orElseThrow();
        admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setMustChangePassword(false);
        appUserRepository.save(admin);

        platformAdminToken = loginAndGetResponse(ADMIN_EMAIL, ADMIN_PASSWORD).get("accessToken").asString();
    }

    @Test
    void onboardOrganization_returns201_andOrgAdminCanLoginWithOrgIdAndMustChangePassword() throws Exception {
        MvcResult onboardResult = mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "acme",
                                  "name": "Acme Corp",
                                  "deviceLimit": 100,
                                  "alertRuleLimit": 50,
                                  "entitlements": ["ASSETS", "TELEMETRY", "DASHBOARD"],
                                  "admin": {
                                    "email": "Admin@Acme.com",
                                    "fullName": "Acme Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.organization.id").isNumber())
                .andExpect(jsonPath("$.organization.key").value("acme"))
                .andExpect(jsonPath("$.organization.name").value("Acme Corp"))
                .andExpect(jsonPath("$.organization.status").value("ACTIVE"))
                .andExpect(jsonPath("$.organization.deviceLimit").value(100))
                .andExpect(jsonPath("$.organization.alertRuleLimit").value(50))
                .andExpect(jsonPath("$.organization.entitlements", containsInAnyOrder("ASSETS", "TELEMETRY", "DASHBOARD")))
                .andExpect(jsonPath("$.organization.userCount").value(1))
                .andExpect(jsonPath("$.admin.id").isNumber())
                .andExpect(jsonPath("$.admin.email").value("admin@acme.com"))
                .andExpect(jsonPath("$.admin.fullName").value("Acme Admin"))
                .andExpect(jsonPath("$.admin.mustChangePassword").value(true))
                .andExpect(jsonPath("$.admin.temporaryPassword").doesNotExist())
                .andExpect(jsonPath("$.admin.password").doesNotExist())
                .andReturn();

        JsonNode onboardJson = jsonMapper.readTree(onboardResult.getResponse().getContentAsString());
        long orgId = onboardJson.get("organization").get("id").asLong();
        long orgAdminId = onboardJson.get("admin").get("id").asLong();

        JsonNode loginJson = loginAndGetResponse("admin@acme.com", "Temp@1234");
        assertThat(loginJson.get("mustChangePassword").asBoolean()).isTrue();

        String orgToken = loginJson.get("accessToken").asString();
        Jwt decoded = jwtDecoder.decode(orgToken);
        assertThat(((Number) decoded.getClaim("org_id")).longValue()).isEqualTo(orgId);
        assertThat(decoded.getClaimAsString("user_type")).isEqualTo("ORG");
        assertThat(decoded.getClaimAsStringList("authorities")).containsExactlyInAnyOrder(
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

        // Verify CurrentUser reads userId, orgId, and userType from SecurityContext Jwt
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(decoded));
        assertThat(currentUser.userId()).isEqualTo(orgAdminId);
        assertThat(currentUser.orgId()).isEqualTo(orgId);
        assertThat(currentUser.requireOrgId()).isEqualTo(orgId);
        assertThat(currentUser.userType()).isEqualTo(UserType.ORG);
        SecurityContextHolder.clearContext();

        // /auth/me and /auth/change-password work for ORG users
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + orgToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@acme.com"))
                .andExpect(jsonPath("$.userType").value("ORG"))
                .andExpect(jsonPath("$.orgId").value(orgId))
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andExpect(jsonPath("$.authorities", containsInAnyOrder(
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

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + orgToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "Temp@1234",
                                  "newPassword": "NewOrgPass@123"
                                }
                                """))
                .andExpect(status().isNoContent());

        JsonNode reloginJson = loginAndGetResponse("admin@acme.com", "NewOrgPass@123");
        assertThat(reloginJson.get("mustChangePassword").asBoolean()).isFalse();
    }

    @Test
    void duplicateOrgKey_returns409_andDuplicateEmail_returns409() throws Exception {
        onboardAcme();

        mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "acme",
                                  "name": "Acme Duplicate",
                                  "deviceLimit": 10,
                                  "alertRuleLimit": 5,
                                  "entitlements": ["ASSETS"],
                                  "admin": {
                                    "email": "other@acme.com",
                                    "fullName": "Other Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "beta_corp",
                                  "name": "Beta Corp",
                                  "deviceLimit": 10,
                                  "alertRuleLimit": 5,
                                  "entitlements": ["ASSETS"],
                                  "admin": {
                                    "email": "ADMIN@ACME.COM",
                                    "fullName": "Beta Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void orgUserCallingPlatformOrganizations_returns403() throws Exception {
        onboardAcme();
        String orgToken = loginAndGetResponse("admin@acme.com", "Temp@1234").get("accessToken").asString();

        mockMvc.perform(get("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + orgToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + orgToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "gamma",
                                  "name": "Gamma Corp",
                                  "deviceLimit": 10,
                                  "alertRuleLimit": 5,
                                  "entitlements": ["ASSETS"],
                                  "admin": {
                                    "email": "admin@gamma.com",
                                    "fullName": "Gamma Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void suspendOrg_blocksAdminLoginWith401_andReactivateAllowsLogin() throws Exception {
        long orgId = onboardAcme();

        mockMvc.perform(patch("/api/v1/platform/organizations/{id}/status", orgId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SUSPENDED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@acme.com",
                                  "password": "Temp@1234"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Organization is suspended"));

        mockMvc.perform(patch("/api/v1/platform/organizations/{id}/status", orgId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "ACTIVE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        loginAndGetResponse("admin@acme.com", "Temp@1234");
    }

    @Test
    void listGetUpdateOrganization_andRejectCoreEntitlementWith400() throws Exception {
        long orgId = onboardAcme();

        mockMvc.perform(get("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].key").value("acme"))
                .andExpect(jsonPath("$.content[0].userCount").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/platform/organizations/{id}", orgId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("acme"))
                .andExpect(jsonPath("$.entitlements", containsInAnyOrder("ASSETS", "TELEMETRY", "DASHBOARD")))
                .andExpect(jsonPath("$.userCount").value(1));

        mockMvc.perform(put("/api/v1/platform/organizations/{id}", orgId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme Updated",
                                  "deviceLimit": 250,
                                  "alertRuleLimit": 100,
                                  "entitlements": ["ASSETS", "ALERTING"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("acme"))
                .andExpect(jsonPath("$.name").value("Acme Updated"))
                .andExpect(jsonPath("$.deviceLimit").value(250))
                .andExpect(jsonPath("$.alertRuleLimit").value(100))
                .andExpect(jsonPath("$.entitlements", containsInAnyOrder("ASSETS", "ALERTING")))
                .andExpect(jsonPath("$.userCount").value(1));

        mockMvc.perform(put("/api/v1/platform/organizations/{id}", orgId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme Core Invalid",
                                  "deviceLimit": 250,
                                  "alertRuleLimit": 100,
                                  "entitlements": ["CORE", "ASSETS"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    private long onboardAcme() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/platform/organizations")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "key": "acme",
                                  "name": "Acme Corp",
                                  "deviceLimit": 100,
                                  "alertRuleLimit": 50,
                                  "entitlements": ["ASSETS", "TELEMETRY", "DASHBOARD"],
                                  "admin": {
                                    "email": "admin@acme.com",
                                    "fullName": "Acme Admin",
                                    "temporaryPassword": "Temp@1234"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        return jsonMapper.readTree(result.getResponse().getContentAsString())
                .get("organization")
                .get("id")
                .asLong();
    }

    private JsonNode loginAndGetResponse(String email, String password) throws Exception {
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

        return jsonMapper.readTree(result.getResponse().getContentAsString());
    }
}
