package com.example.safety;

import com.example.safety.aicameraserver.AICameraService;
import com.example.safety.camera.service.AiAlertService;
import com.example.safety.camera.service.impl.AiAlertServiceImpl;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.Camera;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 任务 3-2 / 3-3 联调测试：
 * 无 JavaCV/FFmpeg/真实 AI 服务时，AICameraService 使用演示帧源 + 本地演示检测结果，
 * 验证异步拉流切帧、报警创建与合并、演示模式不伪造数据库在线状态、摄像头更新同步线程。
 */
@SpringBootTest(properties = {
        "app.tcp.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:safety_task32_test;MODE=MySQL;NON_KEYWORDS=VALUE;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "camera.live.enabled=true",
        "camera.live.demo-fallback=true",
        "camera.live.interval-threshold-ms=250",
        "camera.live.retry-interval-ms=600000",
        "camera.ai.baseUrl=http://127.0.0.1:1/detect",
        "camera.ai.mock-when-unavailable=true",
        "app.ai.image-dir=./target/test-ai-image-task32"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Task32AiCameraServiceTest {
    @Autowired
    private AICameraService aiCameraService;
    @Autowired
    private com.example.safety.camera.service.CameraService cameraService;
    @Autowired
    private AiAlertService aiAlertService;

    @Test
    @DisplayName("AICameraService：演示拉流切帧、报警合并、状态不被伪造、摄像头更新同步启停")
    void cameraStreamProcessingAndAlertIntegration() throws Exception {
        // 1. 三台启用摄像头被加载并进入活跃队列（演示帧源）
        waitUntil(() -> aiCameraService.getLiveCameras().size() >= 3, 10_000);
        assertThat(aiCameraService.getLiveCameras()).containsKeys(1L, 2L, 3L);

        // 2. 演示帧源不伪造数据库在线状态，保持任务 3-1 种子状态：1/0/1
        assertThat(cameraService.getCameraById(1).getStatus()).isEqualTo("1");
        assertThat(cameraService.getCameraById(2).getStatus()).isEqualTo("0");
        assertThat(cameraService.getCameraById(3).getStatus()).isEqualTo("1");

        // 3. 每个摄像头首帧报警（1 个目标），第二帧有效目标增加到 2 个再报警，之后数量不变应合并
        waitUntil(() -> countAlerts(7) >= 2, 10_000);
        Thread.sleep(1200);
        assertThat(countAlerts(7)).isEqualTo(2);
        assertThat(countAlerts(8)).isEqualTo(2);
        assertThat(countAlerts(9)).isEqualTo(2);

        List<AiAlert> alerts = aiAlertService.lambdaQuery()
                .eq(AiAlert::getEquipmentId, 7)
                .orderByAsc(AiAlert::getId)
                .list();
        assertThat(alerts).hasSize(2);
        assertThat(alerts.get(0).getAlertStatus()).isEqualTo("1");
        assertThat(alerts.get(0).getAlertType()).isEqualTo("1");
        assertThat(alerts.get(0).getAlertContent()).contains("未带安全帽").contains("检测人数:1");
        assertThat(alerts.get(1).getAlertContent()).contains("未带安全帽").contains("检测人数:2");
        assertThat(alerts.get(0).getAlertImg()).matches("[a-f0-9]{32}\\.jpg");
        assertThat(alerts.get(1).getAlertImg()).matches("[a-f0-9]{32}\\.jpg");

        AiAlertServiceImpl impl = (AiAlertServiceImpl) aiAlertService;
        for (AiAlert alert : alerts) {
            Path imagePath = impl.resolveImageDir().resolve(alert.getAlertImg());
            assertThat(Files.isRegularFile(imagePath)).isTrue();
            BufferedImage image = ImageIO.read(imagePath.toFile());
            assertThat(image).isNotNull();
            assertThat(image.getWidth()).isEqualTo(1280);
            assertThat(image.getHeight()).isEqualTo(720);
        }

        // 4. 更新摄像头为禁用：线程被取消并从 live/failed 队列移除
        cameraService.updateCamera(new Camera().setId(1L).setIsEnable("0"));
        waitUntil(() -> !aiCameraService.getLiveCameras().containsKey(1L)
                && !aiCameraService.getFailedCameras().containsKey(1L), 5_000);
        assertThat(cameraService.getCameraById(1).getIsEnable()).isEqualTo("0");

        // 5. 重新启用：进入待重启队列，定时任务/手动触发后恢复拉流并重新产生报警
        cameraService.updateCamera(new Camera().setId(1L).setIsEnable("1"));
        assertThat(aiCameraService.getFailedCameras()).containsKey(1L);
        aiCameraService.reloadFailedCameras();
        waitUntil(() -> aiCameraService.getLiveCameras().containsKey(1L), 5_000);
        waitUntil(() -> countAlerts(7) >= 3, 5_000);
        assertThat(countAlerts(7)).isEqualTo(3);

        // 6. 直播地址拼接规则：完整地址直接使用，相对路径按 baseUrl 拼接
        assertThat(aiCameraService.resolveStreamUrl(new Camera().setWvpOpenUrl("http://127.0.0.1:8068/hls/cam1/index.m3u8")))
                .isEqualTo("http://127.0.0.1:8068/hls/cam1/index.m3u8");
        assertThat(aiCameraService.resolveStreamUrl(new Camera().setWvpOpenUrl("/live/test1")))
                .isEqualTo("http://127.0.0.1:8068/live/test1/index.m3u8");

        cleanImages(impl.resolveImageDir());
    }

    private long countAlerts(int equipmentId) {
        return aiAlertService.lambdaQuery().eq(AiAlert::getEquipmentId, equipmentId).count();
    }

    private void waitUntil(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(100);
        }
        assertThat(condition.getAsBoolean()).as("等待条件超时：" + timeoutMs + "ms").isTrue();
    }

    private void cleanImages(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return;
        }
        try (var stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                }
            });
        } catch (Exception ignored) {
        }
    }
}