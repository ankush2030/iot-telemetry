package com.ankush.iot.platform;

import com.ankush.iot.platform.catalog.repository.AssetTemplateDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTemplateRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeRepository;
import com.ankush.iot.platform.catalog.repository.DataPointRepository;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class AssetTemplateIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@iot.local";
    private static final String ADMIN_PASSWORD = "AdminPass123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AssetTemplateDataPointRepository assetTemplateDataPointRepository;

    @Autowired
    private AssetTemplateRepository assetTemplateRepository;

    @Autowired
    private AssetTypeDataPointRepository assetTypeDataPointRepository;

    @Autowired
    private AssetTypeRepository assetTypeRepository;

    @Autowired
    private DataPointRepository dataPointRepository;

    private String platformAdminToken;

    @BeforeEach
    void setUp() throws Exception {
        SecurityContextHolder.clearContext();

        assetTemplateDataPointRepository.deleteAll();
        assetTemplateRepository.deleteAll();
        assetTypeDataPointRepository.deleteAll();
        assetTypeRepository.deleteAll();
        dataPointRepository.deleteAll();

        AppUser admin = appUserRepository.findByEmail(ADMIN_EMAIL).orElseThrow();
        admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setMustChangePassword(false);
        appUserRepository.save(admin);

        platformAdminToken = loginAndGetToken(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    @Test
    void createTemplate_returns201_withDataPointsOrderedByKey_andSupportsGetAndListFilter() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long pumpId = createAssetType("pump", "Pump");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long modeDpId = createDataPoint("mode", "Mode", "ENUM");
        long tempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C", "minValue": -10, "maxValue": 50 }
                """.formatted(tempDpId));
        long modeMappingId = addMapping(hvacId, modeDpId, """
                { "dataPointId": %d, "allowedValues": ["cool", "heat"] }
                """.formatted(modeDpId));
        long pumpTempMappingId = addMapping(pumpId, tempDpId, """
                { "dataPointId": %d, "unit": "F", "minValue": 0, "maxValue": 200 }
                """.formatted(tempDpId));

        MvcResult createResult = mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "rooftop_v1",
                                  "name": "Rooftop HVAC v1",
                                  "description": "Standard rooftop unit",
                                  "assetTypeDataPointIds": [%d, %d]
                                }
                                """.formatted(hvacId, tempMappingId, modeMappingId)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.assetTypeId").value(hvacId))
                .andExpect(jsonPath("$.assetTypeKey").value("hvac"))
                .andExpect(jsonPath("$.key").value("rooftop_v1"))
                .andExpect(jsonPath("$.name").value("Rooftop HVAC v1"))
                .andExpect(jsonPath("$.description").value("Standard rooftop unit"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.dataPoints[*].dataPointKey", contains("mode", "temperature")))
                .andExpect(jsonPath("$.dataPoints[0].id").value(modeMappingId))
                .andExpect(jsonPath("$.dataPoints[0].allowedValues", contains("cool", "heat")))
                .andExpect(jsonPath("$.dataPoints[1].id").value(tempMappingId))
                .andExpect(jsonPath("$.dataPoints[1].unit").value("C"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();

        long templateId = jsonMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();
        assertThat(createResult.getResponse().getHeader("Location"))
                .isEqualTo("/api/v1/catalog/asset-templates/" + templateId);

        createTemplate(pumpId, "booster_v1", "Booster Pump v1", pumpTempMappingId);

        mockMvc.perform(get("/api/v1/catalog/asset-templates/{id}", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("rooftop_v1"))
                .andExpect(jsonPath("$.dataPoints[*].dataPointKey", contains("mode", "temperature")));

        mockMvc.perform(get("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/v1/catalog/asset-templates")
                        .param("assetTypeId", String.valueOf(hvacId))
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].key").value("rooftop_v1"))
                .andExpect(jsonPath("$.content[0].dataPoints[*].dataPointKey", contains("mode", "temperature")));
    }

    @Test
    void duplicateKeyWithinSameAssetType_returns409_andSameKeyOnDifferentAssetType_isAllowed() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long pumpId = createAssetType("pump", "Pump");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long hvacTempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));
        long pumpTempMappingId = addMapping(pumpId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));

        createTemplate(hvacId, "standard_v1", "HVAC Standard", hvacTempMappingId);

        mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "standard_v1",
                                  "name": "Duplicate HVAC",
                                  "assetTypeDataPointIds": [%d]
                                }
                                """.formatted(hvacId, hvacTempMappingId)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "standard_v1",
                                  "name": "Pump Standard",
                                  "assetTypeDataPointIds": [%d]
                                }
                                """.formatted(pumpId, pumpTempMappingId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assetTypeId").value(pumpId))
                .andExpect(jsonPath("$.key").value("standard_v1"));
    }

    @Test
    void mappingFromDifferentAssetType_returns400() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long pumpId = createAssetType("pump", "Pump");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long pumpTempMappingId = addMapping(pumpId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));

        mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "bad_mapping",
                                  "name": "Bad Mapping Template",
                                  "assetTypeDataPointIds": [%d]
                                }
                                """.formatted(hvacId, pumpTempMappingId)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(
                        "AssetTypeDataPoint " + pumpTempMappingId + " belongs to a different asset type"));
    }

    @Test
    void missingAssetTypeDataPointId_returns404() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");

        mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "missing_dp",
                                  "name": "Missing Mapping Template",
                                  "assetTypeDataPointIds": [999999]
                                }
                                """.formatted(hvacId)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void emptyDataPointSetOnCreateAndUpdate_returns400() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long tempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));

        mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "empty_create",
                                  "name": "Empty Create",
                                  "assetTypeDataPointIds": []
                                }
                                """.formatted(hvacId)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        long templateId = createTemplate(hvacId, "valid_tpl", "Valid Template", tempMappingId);

        mockMvc.perform(put("/api/v1/catalog/asset-templates/{id}", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Empty Update",
                                  "description": "Should fail",
                                  "assetTypeDataPointIds": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void update_replacesDataPointSelection() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long humidityDpId = createDataPoint("humidity", "Humidity", "NUMBER");
        long fanDpId = createDataPoint("fan_on", "Fan On", "BOOLEAN");

        long tempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));
        long humidityMappingId = addMapping(hvacId, humidityDpId, """
                { "dataPointId": %d, "unit": "%%" }
                """.formatted(humidityDpId));
        long fanMappingId = addMapping(hvacId, fanDpId, """
                { "dataPointId": %d }
                """.formatted(fanDpId));

        long templateId = createTemplate(hvacId, "office_v1", "Office Unit", tempMappingId, humidityMappingId);

        mockMvc.perform(put("/api/v1/catalog/asset-templates/{id}", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Office Unit Updated",
                                  "description": "Swapped selection",
                                  "assetTypeDataPointIds": [%d, %d]
                                }
                                """.formatted(humidityMappingId, fanMappingId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("office_v1"))
                .andExpect(jsonPath("$.name").value("Office Unit Updated"))
                .andExpect(jsonPath("$.description").value("Swapped selection"))
                .andExpect(jsonPath("$.dataPoints.length()").value(2))
                .andExpect(jsonPath("$.dataPoints[*].dataPointKey", contains("fan_on", "humidity")));

        mockMvc.perform(get("/api/v1/catalog/asset-templates/{id}", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataPoints[*].dataPointKey", contains("fan_on", "humidity")));
    }

    @Test
    void patchStatus_changesStatusAndNothingElse() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long tempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));
        long templateId = createTemplate(hvacId, "status_tpl", "Status Template", tempMappingId);

        mockMvc.perform(patch("/api/v1/catalog/asset-templates/{id}/status", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "ARCHIVED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.key").value("status_tpl"))
                .andExpect(jsonPath("$.name").value("Status Template"))
                .andExpect(jsonPath("$.dataPoints[*].id", contains((int) tempMappingId)));
    }

    @Test
    void delete_removesTemplateAndItsSelectionRows_andAllowsMappingRemovalAfterwards() throws Exception {
        long hvacId = createAssetType("hvac", "HVAC");
        long tempDpId = createDataPoint("temperature", "Temperature", "NUMBER");
        long tempMappingId = addMapping(hvacId, tempDpId, """
                { "dataPointId": %d, "unit": "C" }
                """.formatted(tempDpId));
        long templateId = createTemplate(hvacId, "delete_tpl", "Delete Template", tempMappingId);

        assertThat(assetTemplateDataPointRepository.existsByAssetTypeDataPointId(tempMappingId)).isTrue();

        // Regression: AssetTypeDataPointController remove endpoint blocks with 409 while in use
        mockMvc.perform(delete("/api/v1/catalog/asset-types/{assetTypeId}/data-points/{dataPointId}",
                        hvacId, tempDpId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "Cannot remove: this data point mapping is used by one or more asset templates"));

        mockMvc.perform(delete("/api/v1/catalog/asset-templates/{id}", templateId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isNoContent());

        assertThat(assetTemplateRepository.findById(templateId)).isEmpty();
        assertThat(assetTemplateDataPointRepository.existsByAssetTypeDataPointId(tempMappingId)).isFalse();

        // Once the template is deleted, removing the mapping succeeds
        mockMvc.perform(delete("/api/v1/catalog/asset-types/{assetTypeId}/data-points/{dataPointId}",
                        hvacId, tempDpId)
                        .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isNoContent());
    }

    // ---------- helpers ----------

    private long createAssetType(String key, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/catalog/asset-types")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "key": "%s", "name": "%s" }
                                """.formatted(key, name)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createDataPoint(String key, String name, String dataType) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/catalog/data-points")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "key": "%s", "name": "%s", "dataType": "%s" }
                                """.formatted(key, name, dataType)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long addMapping(long assetTypeId, long dataPointId, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/catalog/asset-types/{assetTypeId}/data-points", assetTypeId)
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createTemplate(long assetTypeId, String key, String name, long... mappingIds) throws Exception {
        StringBuilder idsJson = new StringBuilder("[");
        for (int i = 0; i < mappingIds.length; i++) {
            if (i > 0) {
                idsJson.append(", ");
            }
            idsJson.append(mappingIds[i]);
        }
        idsJson.append("]");

        MvcResult result = mockMvc.perform(post("/api/v1/catalog/asset-templates")
                        .header("Authorization", "Bearer " + platformAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetTypeId": %d,
                                  "key": "%s",
                                  "name": "%s",
                                  "assetTypeDataPointIds": %s
                                }
                                """.formatted(assetTypeId, key, name, idsJson)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = jsonMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asString();
    }
}
