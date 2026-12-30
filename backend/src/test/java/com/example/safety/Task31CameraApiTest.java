package com.example.safety;

import com.example.safety.entity.DeviceType;
import com.example.safety.service.DeviceTypeService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务 3-1 摄像头接口集成测试：列表、筛选、详情、修改、唯一性校验、设备增删联动。
 */
@SpringBootTest(properties = {"app.tcp.enabled=false", "camera.live.enabled=false"})
@AutoConfigureMockMvc
@Transactional
class Task31CameraApiTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private DeviceTypeService deviceTypeService;

    private String token;

    @BeforeEach
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        token = body.path("data").path("token").asText();
        assertThat(token).hasSize(44);
    }

    private String auth() {
        return "Bearer " + token;
    }

    @Test
    @DisplayName("POST /camera/list：分页查询并支持设备名称/编号/位置/状态筛选")
    void listSupportsFiltersAndPagination() throws Exception {
        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data.records.length()").value(3))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.records[0].assetName").exists())
                .andExpect(jsonPath("$.data.records[0].assetCode").exists())
                .andExpect(jsonPath("$.data.records[0].locationName").exists())
                .andExpect(jsonPath("$.data.records[0].createTime").exists());

        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetName\":\"塔吊\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].assetCode").value("DEV-CAM-002"));

        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetCode\":\"CAM-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].assetCode").value("DEV-CAM-001"));

        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"locationTypeId\":4,\"status\":\"0\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].assetCode").value("DEV-CAM-002"));

        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pageNum\":1,\"pageSize\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(2))
                .andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.total").value(3));
    }

    @Test
    @DisplayName("POST /camera/get/{id} 与 /camera/update：关联字段、修改及旧表同步")
    void detailAndUpdateWork() throws Exception {
        mockMvc.perform(post("/camera/get/1").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.assetCode").value("DEV-CAM-001"))
                .andExpect(jsonPath("$.data.assetName").value("南门AI摄像头"))
                .andExpect(jsonPath("$.data.locationName").exists());

        String update = "{\"id\":1,\"status\":\"0\",\"isEnable\":\"1\","
                + "\"wvpOpenUrl\":\"http://localhost:8068/hls/test1/index.m3u8\","
                + "\"aiMonitorType\":\"1,2,3,6\",\"sort\":10,\"remark\":\"南门监控摄像头\"}";
        mockMvc.perform(post("/camera/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/camera/get/1").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("0"))
                .andExpect(jsonPath("$.data.isEnable").value("1"))
                .andExpect(jsonPath("$.data.wvpOpenUrl").value("http://localhost:8068/hls/test1/index.m3u8"))
                .andExpect(jsonPath("$.data.aiMonitorType").value("1,2,3,6"))
                .andExpect(jsonPath("$.data.sort").value(10))
                .andExpect(jsonPath("$.data.remark").value("南门监控摄像头"));

        // 旧版摄像头表已同步状态与播放地址
        MvcResult legacy = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/cameras/all").header("Authorization", auth()))
                .andExpect(status().isOk()).andReturn();
        JsonNode legacyCam = null;
        for (JsonNode node : objectMapper.readTree(legacy.getResponse().getContentAsByteArray()).path("data")) {
            if (node.path("deviceId").asLong() == 7L) {
                legacyCam = node;
            }
        }
        assertThat(legacyCam).isNotNull();
        assertThat(legacyCam.path("status").asText()).isEqualTo("OFFLINE");
        assertThat(legacyCam.path("streamUrl").asText()).isEqualTo("http://localhost:8068/hls/test1/index.m3u8");
    }

    @Test
    @DisplayName("POST /camera/update：ID 必填、状态合法、assetId 唯一且排除当前记录")
    void updateValidatesDataConsistency() throws Exception {
        mockMvc.perform(post("/camera/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("摄像头ID不能为空"));

        mockMvc.perform(post("/camera/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":1,\"status\":\"9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // 摄像头 1 绑定摄像头 2 的 assetId（8）应被拒绝
        mockMvc.perform(post("/camera/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":1,\"assetId\":8}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // 携带自身 assetId（7）允许更新
        mockMvc.perform(post("/camera/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":1,\"assetId\":7,\"sort\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("设备新增/删除（摄像头类型）同步新增/删除 device_camera 数据")
    void deviceCreateAndDeleteSyncCamera() throws Exception {
        DeviceType cameraType = deviceTypeService.lambdaQuery()
                .eq(DeviceType::getTypeCode, "TYPE-CAMERA").one();
        assertThat(cameraType).isNotNull();

        String deviceJson = "{\"deviceCode\":\"DEV-CAM-TEST\",\"deviceName\":\"联调测试摄像头\","
                + "\"locationId\":5,\"typeId\":" + cameraType.getId() + "}";
        MvcResult created = mockMvc.perform(post("/api/devices").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(deviceJson))
                .andExpect(status().isOk())
                .andReturn();
        long assetId = objectMapper.readTree(created.getResponse().getContentAsByteArray())
                .path("data").path("id").asLong();
        assertThat(assetId).isPositive();

        Set<String> codes = listAssetCodes("DEV-CAM-TEST");
        assertThat(codes).containsExactly("DEV-CAM-TEST");

        mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetCode\":\"DEV-CAM-TEST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].assetId").value(assetId))
                .andExpect(jsonPath("$.data.records[0].status").value("0"))
                .andExpect(jsonPath("$.data.records[0].isEnable").value("1"))
                .andExpect(jsonPath("$.data.records[0].assetName").value("联调测试摄像头"));

        mockMvc.perform(delete("/api/devices/" + assetId).header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        Set<String> afterDelete = listAssetCodes("DEV-CAM-TEST");
        assertThat(afterDelete).isEmpty();

        // 旧版摄像头也同步删除
        MvcResult legacy = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/cameras/all").header("Authorization", auth()))
                .andExpect(status().isOk()).andReturn();
        JsonNode legacyData = objectMapper.readTree(legacy.getResponse().getContentAsByteArray()).path("data");
        boolean stillExists = false;
        for (JsonNode node : legacyData) {
            if (node.path("deviceId").asLong() == assetId) {
                stillExists = true;
            }
        }
        assertThat(stillExists).isFalse();
    }

    private Set<String> listAssetCodes(String code) throws Exception {
        MvcResult result = mockMvc.perform(post("/camera/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetCode\":\"" + code + "\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsByteArray())
                .path("data").path("records");
        Set<String> codes = new HashSet<>();
        for (JsonNode node : records) {
            codes.add(node.path("assetCode").asText());
        }
        return codes;
    }
}