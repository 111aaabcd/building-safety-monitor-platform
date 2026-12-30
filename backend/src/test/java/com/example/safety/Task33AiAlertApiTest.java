package com.example.safety;

import com.example.safety.camera.service.AiAlertService;
import com.example.safety.camera.service.impl.AiAlertServiceImpl;
import com.example.safety.entity.camera.AIDetectionResult;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.Camera;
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

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务 3-3 集成测试：检测结果合并算法、报警创建与图片重绘、报警查询/详情/处理接口。
 */
@SpringBootTest(properties = {
        "app.tcp.enabled=false",
        "camera.live.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:safety_task33_test;MODE=MySQL;NON_KEYWORDS=VALUE;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.ai.image-dir=./target/test-ai-image-task33"
})
@AutoConfigureMockMvc
@Transactional
class Task33AiAlertApiTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private AiAlertService aiAlertService;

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

    private AiAlert seedAlert(int equipmentId, String type, String status, Date alertTime, String content) {
        AiAlert alert = new AiAlert();
        alert.setAlertTime(alertTime);
        alert.setAlertType(type);
        alert.setAlertContent(content);
        alert.setAlertStatus(status);
        alert.setEquipmentId(equipmentId);
        alert.setCreateTime(alertTime);
        alert.setUpdateTime(alertTime);
        aiAlertService.save(alert);
        return alert;
    }

    @Test
    @DisplayName("AIDetectionResult：反序列化、类型名称与报警合并判断")
    void detectionResultAlgorithm() throws Exception {
        String json = "[{\"type\":1,\"total_objects\":2,\"valid_count\":1,\"boxes\":[{\"x1\":10.5,\"y1\":20,\"x2\":80,\"y2\":120,\"confidence\":0.87}]}]";
        List<AIDetectionResult> list = objectMapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<AIDetectionResult>>() {
        });
        assertThat(list).hasSize(1);
        AIDetectionResult one = list.get(0);
        assertThat(one.getType()).isEqualTo(1);
        assertThat(one.getTotalObjects()).isEqualTo(2);
        assertThat(one.getValidCount()).isEqualTo(1);
        assertThat(one.getBoxes()).hasSize(1);
        assertThat(one.getBoxes().get(0).getConfidence()).isEqualTo(0.87);
        assertThat(one.getTypeName()).isEqualTo("未带安全帽");
        assertThat(new AIDetectionResult().setType(3).getTypeName()).isEqualTo("工作现场吸烟");
        assertThat(new AIDetectionResult().setType(6).getTypeName()).isEqualTo("工作现场明火");
        assertThat(new AIDetectionResult().setType(99).getTypeName()).isEqualTo("未知");

        assertThat(AIDetectionResult.isValidDetectionResult(null)).isFalse();
        assertThat(AIDetectionResult.isValidDetectionResult(List.of())).isFalse();
        assertThat(AIDetectionResult.isValidDetectionResult(List.of(new AIDetectionResult().setType(1).setValidCount(0)))).isFalse();
        assertThat(AIDetectionResult.isValidDetectionResult(list)).isTrue();

        List<AIDetectionResult> oldOne = List.of(new AIDetectionResult().setType(1).setValidCount(1));
        List<AIDetectionResult> newOne = List.of(new AIDetectionResult().setType(1).setValidCount(1));
        List<AIDetectionResult> newTwo = List.of(new AIDetectionResult().setType(1).setValidCount(2));
        List<AIDetectionResult> newZero = List.of(new AIDetectionResult().setType(1).setValidCount(0));
        List<AIDetectionResult> newMoreTypes = Arrays.asList(
                new AIDetectionResult().setType(1).setValidCount(1),
                new AIDetectionResult().setType(3).setValidCount(1));
        List<AIDetectionResult> newDifferentType = List.of(new AIDetectionResult().setType(2).setValidCount(1));

        assertThat(AIDetectionResult.checkDetectionResult(null, newOne)).isTrue();
        assertThat(AIDetectionResult.checkDetectionResult(List.of(), newOne)).isTrue();
        assertThat(AIDetectionResult.checkDetectionResult(oldOne, newOne)).isFalse();
        assertThat(AIDetectionResult.checkDetectionResult(oldOne, newZero)).isFalse();
        assertThat(AIDetectionResult.checkDetectionResult(oldOne, newTwo)).isTrue();
        assertThat(AIDetectionResult.checkDetectionResult(oldOne, newMoreTypes)).isTrue();
        assertThat(AIDetectionResult.checkDetectionResult(oldOne, newDifferentType)).isTrue();
    }

    @Test
    @DisplayName("AiAlertService.insertByCamera：写入报警并生成带检测框的重绘图片")
    void insertByCameraCreatesAlertAndImage() throws Exception {
        Camera camera = new Camera().setId(1L).setAssetId(7L).setAssetName("南门AI摄像头");
        BufferedImage image = new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(120, 150, 180));
        g.fillRect(0, 0, 640, 480);
        g.dispose();

        AIDetectionResult type1 = new AIDetectionResult().setType(1).setValidCount(2).setTotalObjects(3)
                .setBoxes(new ArrayList<>(List.of(
                        box(100, 120, 200, 300, 0.91),
                        box(320, 140, 430, 330, 0.84))));
        AIDetectionResult type3 = new AIDetectionResult().setType(3).setValidCount(1).setTotalObjects(1)
                .setBoxes(List.of(box(450, 80, 520, 170, 0.77)));
        AIDetectionResult zero = new AIDetectionResult().setType(6).setValidCount(0).setTotalObjects(0).setBoxes(List.of());

        int rows = aiAlertService.insertByCamera(List.of(type1, type3, zero), camera, image);
        assertThat(rows).isEqualTo(1);

        AiAlert generated = aiAlertService.lambdaQuery()
                .eq(AiAlert::getEquipmentId, 7)
                .isNotNull(AiAlert::getAlertImg)
                .orderByDesc(AiAlert::getId)
                .last("limit 1")
                .one();
        assertThat(generated).isNotNull();
        assertThat(generated.getAlertStatus()).isEqualTo("1");
        assertThat(generated.getAlertType()).isEqualTo("1,3");
        assertThat(generated.getAlertContent())
                .contains("异常类型：未带安全帽,检测人数:2")
                .contains("异常类型：工作现场吸烟,检测人数:1");
        assertThat(generated.getAlertImg()).matches("[a-f0-9]{32}\\.jpg");
        assertThat(generated.getAlertTime()).isNotNull();

        AiAlertServiceImpl impl = (AiAlertServiceImpl) aiAlertService;
        Path imagePath = impl.resolveImageDir().resolve(generated.getAlertImg());
        assertThat(Files.isRegularFile(imagePath)).isTrue();
        BufferedImage redrawn = ImageIO.read(imagePath.toFile());
        assertThat(redrawn).isNotNull();
        assertThat(redrawn.getWidth()).isEqualTo(640);
        assertThat(redrawn.getHeight()).isEqualTo(480);
        // 检测框边线应为红色
        Color border = new Color(redrawn.getRGB(100, 180));
        assertThat(border.getRed()).isGreaterThan(150);
        assertThat(border.getRed()).isGreaterThan(border.getGreen() + 40);

        MvcResult imageResult = mockMvc.perform(get("/aiAlert/image/" + generated.getAlertImg()).header("Authorization", auth()))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(imageResult.getResponse().getContentAsByteArray().length).isGreaterThan(1000);

        mockMvc.perform(get("/ai-image/" + generated.getAlertImg()))
                .andExpect(status().isOk());

        Files.deleteIfExists(imagePath);
    }

    @Test
    @DisplayName("AiAlert 接口：列表筛选分页、详情、报警处置与鉴权")
    void alertQueryDetailAndHandleApi() throws Exception {
        long now = System.currentTimeMillis();
        Date older = new Date(now - 60_000);
        Date newer = new Date(now);
        AiAlert a = seedAlert(7, "1", "1", older, "检测到异常目标，异常类型：未带安全帽,检测人数:1");
        AiAlert b = seedAlert(8, "3", "3", newer, "检测到异常目标，异常类型：工作现场吸烟,检测人数:1");

        // 列表：按 alert_time desc，关联设备名称/编号/位置
        mockMvc.perform(post("/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(b.getId()))
                .andExpect(jsonPath("$.data.records[0].assetName").value("塔吊全景摄像头"))
                .andExpect(jsonPath("$.data.records[0].code").value("DEV-CAM-002"))
                .andExpect(jsonPath("$.data.records[0].locationName").exists())
                .andExpect(jsonPath("$.data.records[0].alertPosition").exists())
                .andExpect(jsonPath("$.data.records[0].alertTime").exists());

        // 按设备编号模糊
        mockMvc.perform(post("/api/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetCode\":\"CAM-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(a.getId()))
                .andExpect(jsonPath("$.data.records[0].code").value("DEV-CAM-001"));

        // 按报警类型模糊、状态精确
        mockMvc.perform(post("/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"alertType\":\"3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(b.getId()));
        mockMvc.perform(post("/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"alertStatus\":\"1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(a.getId()));

        // 时间范围筛选（只返回 newer 的 b）
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String start = fmt.format(new Date(now - 20_000));
        String end = fmt.format(new Date(now + 20_000));
        mockMvc.perform(post("/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTime\":\"" + start + "\",\"endTime\":\"" + end + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(b.getId()));

        // 分页
        mockMvc.perform(post("/aiAlert/selectPage").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pageNum\":2,\"pageSize\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(1))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(a.getId()));

        // 详情
        mockMvc.perform(post("/aiAlert/get/" + a.getId()).header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(a.getId()))
                .andExpect(jsonPath("$.data.alertContent").value(a.getAlertContent()))
                .andExpect(jsonPath("$.data.code").value("DEV-CAM-001"))
                .andExpect(jsonPath("$.data.assetName").value("南门AI摄像头"));

        // 处理报警
        mockMvc.perform(post("/aiAlert/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + a.getId() + ",\"alertStatus\":\"3\",\"handleContent\":\"已通知安全员现场整改\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        AiAlert handled = aiAlertService.getAiAlertById(a.getId());
        assertThat(handled.getAlertStatus()).isEqualTo("3");
        assertThat(handled.getHandleContent()).isEqualTo("已通知安全员现场整改");
        assertThat(handled.getHandleBy()).isNotBlank();
        assertThat(handled.getHandleTime()).isNotNull();
        assertThat(handled.getUpdateTime()).isNotNull();
        assertThat(handled.getUpdateUserId()).isNotNull();

        mockMvc.perform(post("/aiAlert/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"alertStatus\":\"3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/aiAlert/selectPage").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    private AIDetectionResult.DetectionBox box(double x1, double y1, double x2, double y2, double confidence) {
        AIDetectionResult.DetectionBox box = new AIDetectionResult.DetectionBox();
        box.setX1(x1);
        box.setY1(y1);
        box.setX2(x2);
        box.setY2(y2);
        box.setConfidence(confidence);
        return box;
    }
}