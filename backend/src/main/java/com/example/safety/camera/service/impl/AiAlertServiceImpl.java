package com.example.safety.camera.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.camera.service.AiAlertService;
import com.example.safety.common.BPage;
import com.example.safety.entity.camera.AIDetectionResult;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.AiAlertParam;
import com.example.safety.mapper.AiAlertMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 任务 3-3 AI 监测报警服务实现：
 * 创建报警记录、应用报警合并策略在上层完成、对检测帧重绘检测框并保存到 ai_image 目录。
 */
@Service
public class AiAlertServiceImpl extends ServiceImpl<AiAlertMapper, AiAlert> implements AiAlertService {
    private static final Logger log = LoggerFactory.getLogger(AiAlertServiceImpl.class);
    private static final String ALIBABA_FONT = "fonts/AlibabaPuHuiTi-2-55-Regular.otf";
    private static final String FALLBACK_FONT = "fonts/simhei.ttf";

    @Value("${app.ai.image-dir:./ai_image}")
    private String imageDir;

    private Font font;
    private String fontSource = "default";

    @PostConstruct
    public void init() {
        // 优先使用任务书要求的阿里巴巴普惠体；本机未提供该文件时使用随项目打包的黑体兜底，仍失败则用系统逻辑字体。
        Resource alibaba = new ClassPathResource(ALIBABA_FONT);
        if (alibaba.exists()) {
            if (loadFont(alibaba, ALIBABA_FONT)) {
                return;
            }
        }
        Resource fallback = new ClassPathResource(FALLBACK_FONT);
        if (fallback.exists()) {
            if (loadFont(fallback, FALLBACK_FONT)) {
                return;
            }
        }
        font = new Font("Microsoft YaHei", Font.BOLD, 14);
        if ("Dialog".equalsIgnoreCase(font.getFamily()) || !font.canDisplay('警')) {
            font = new Font(Font.SANS_SERIF, Font.BOLD, 14);
        }
        fontSource = "system:" + font.getFamily();
        log.warn("未找到 fonts/AlibabaPuHuiTi-2-55-Regular.otf 或 fonts/simhei.ttf，检测框标签使用系统字体 {}", font.getFamily());
    }

    private boolean loadFont(Resource resource, String path) {
        try (InputStream is = resource.getInputStream()) {
            Font baseFont = Font.createFont(Font.TRUETYPE_FONT, is);
            font = baseFont.deriveFont(Font.BOLD, 14);
            fontSource = path;
            log.info("AI 报警图片重绘字体已加载：{}", path);
            return true;
        } catch (IOException | FontFormatException e) {
            log.error("字体加载失败：{}", path, e);
            return false;
        }
    }

    @Override
    public BPage<AiAlert> selectPage(AiAlertParam aiAlertParam) {
        AiAlertParam param = aiAlertParam == null ? new AiAlertParam() : aiAlertParam;
        BPage<AiAlert> page = getBaseMapper().selectPage(param.parse(), param);
        if (page != null && page.getRecords() != null) {
            for (AiAlert alert : page.getRecords()) {
                if (alert.getAlertPosition() == null) {
                    alert.setAlertPosition(alert.getLocationName());
                }
            }
        }
        return page;
    }

    @Override
    public Integer insertByCamera(List<AIDetectionResult> results, Camera camera, BufferedImage image) {
        if (results == null || camera == null) {
            return 0;
        }
        AiAlert aiAlert = new AiAlert();
        Date now = new Date();
        aiAlert.setAlertTime(now);
        aiAlert.setAlertStatus("1");
        aiAlert.setEquipmentId(camera.getAssetId() == null ? null : camera.getAssetId().intValue());
        aiAlert.setCreateTime(now);
        aiAlert.setUpdateTime(now);

        for (AIDetectionResult result : results) {
            if (result != null && result.getValidCount() != null && result.getValidCount() > 0) {
                aiAlert.addAlertType(String.valueOf(result.getType()));
                aiAlert.addAlertContent(String.format("检测到异常目标，异常类型：%s,检测人数:%d",
                        result.getTypeName(), result.getValidCount()));
            }
        }
        if (aiAlert.getAlertType() == null) {
            // 没有有效目标时不生成报警
            return 0;
        }

        if (image != null) {
            try {
                String fileName = generateDetectionImage(results, image);
                aiAlert.setAlertImg(fileName);
            } catch (IOException e) {
                log.error("生成 AI 报警重绘图片失败，摄像头ID：{}", camera.getId(), e);
            }
        }

        int rows = getBaseMapper().insert(aiAlert);
        log.info("生成 AI 报警记录，id：{}，设备资产ID：{}，类型：{}，图片：{}",
                aiAlert.getId(), aiAlert.getEquipmentId(), aiAlert.getAlertType(), aiAlert.getAlertImg());
        return rows;
    }

    @Override
    public AiAlert getAiAlertById(Integer id) {
        if (id == null) {
            return null;
        }
        AiAlert alert = getBaseMapper().getAiAlertById(id);
        if (alert != null && alert.getAlertPosition() == null) {
            alert.setAlertPosition(alert.getLocationName());
        }
        return alert;
    }

    /**
     * 保存重绘后的检测图片到 ai_image 目录，返回随机文件名。
     */
    public String generateDetectionImage(List<AIDetectionResult> results, BufferedImage image) throws IOException {
        Path aiImageDir = resolveImageDir();
        if (!Files.exists(aiImageDir)) {
            Files.createDirectories(aiImageDir);
        }
        BufferedImage output = image;
        if (results != null) {
            for (AIDetectionResult result : results) {
                if (result != null && result.getValidCount() != null && result.getValidCount() > 0) {
                    output = drawDetectionBoxes(output, result.getBoxes(), result.getTypeName());
                }
            }
        }
        if (output == null) {
            throw new IOException("待保存的检测图片为空");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + ".jpg";
        File target = new File(aiImageDir.toFile(), fileName);
        if (!javax.imageio.ImageIO.write(output, "jpg", target)) {
            throw new IOException("ImageIO 无法写出 JPG 图片：" + target.getAbsolutePath());
        }
        return fileName;
    }

    public Path resolveImageDir() {
        String configured = imageDir == null || imageDir.isBlank() ? "./ai_image" : imageDir;
        Path path = Paths.get(configured);
        if (!path.isAbsolute()) {
            path = Paths.get(System.getProperty("user.dir"), configured);
        }
        return path.toAbsolutePath().normalize();
    }

    /**
     * 在图像副本上绘制多个检测框和标签。
     */
    public BufferedImage drawDetectionBoxes(BufferedImage originalImage,
                                            List<AIDetectionResult.DetectionBox> detectionBoxes,
                                            String label) {
        if (originalImage == null) {
            return null;
        }
        BufferedImage image = new BufferedImage(
                originalImage.getWidth(),
                originalImage.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D g2d = image.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.drawImage(originalImage, 0, 0, null);
            g2d.setColor(Color.RED);
            g2d.setStroke(new BasicStroke(2));
            g2d.setFont(font);
            if (detectionBoxes != null && !detectionBoxes.isEmpty()) {
                for (AIDetectionResult.DetectionBox box : detectionBoxes) {
                    if (box != null) {
                        drawSingleBox(g2d, box, label == null ? "未知" : label, image);
                    }
                }
            }
        } finally {
            g2d.dispose();
        }
        return image;
    }

    private void drawSingleBox(Graphics2D g2d, AIDetectionResult.DetectionBox box, String label, BufferedImage image) {
        if (box.getX1() == null || box.getY1() == null || box.getX2() == null || box.getY2() == null) {
            return;
        }
        int maxW = image.getWidth();
        int maxH = image.getHeight();
        int x1 = clamp((int) Math.round(box.getX1()), 0, Math.max(0, maxW - 1));
        int y1 = clamp((int) Math.round(box.getY1()), 0, Math.max(0, maxH - 1));
        int x2 = clamp((int) Math.round(box.getX2()), 0, maxW);
        int y2 = clamp((int) Math.round(box.getY2()), 0, maxH);
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        g2d.setColor(Color.RED);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRect(x1, y1, x2 - x1, y2 - y1);

        double confidence = box.getConfidence() == null ? 0.0 : box.getConfidence();
        String displayText = String.format("%s (%.2f)", label, confidence);
        FontMetrics metrics = g2d.getFontMetrics();
        int textWidth = metrics.stringWidth(displayText);
        int textHeight = metrics.getHeight();
        int bgX = clamp(x1, 0, Math.max(0, maxW - textWidth - 8));
        int bgY = y1 - textHeight;
        if (bgY < 0) {
            bgY = Math.min(y1, Math.max(0, maxH - textHeight));
        }
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRect(bgX, bgY, textWidth + 8, textHeight);
        g2d.setColor(Color.WHITE);
        g2d.drawString(displayText, bgX + 4, bgY + metrics.getAscent());
    }

    private int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        return Math.min(value, max);
    }
}