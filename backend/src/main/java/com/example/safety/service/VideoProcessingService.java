package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.safety.common.BusinessException;
import com.example.safety.common.PageResult;
import com.example.safety.entity.Camera;
import com.example.safety.entity.VideoProcessTask;
import com.example.safety.mapper.CameraBaseMapper;
import com.example.safety.mapper.VideoProcessTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 监控视频图像处理：
 * 1) 本机有 FFmpeg 且摄像头流地址可用时，真实执行抽帧；
 * 2) 没有 FFmpeg 或流地址不可达时，生成带说明文字的 SVG 占位帧，保证流程可演示；
 * 3) AI 识别调用 AiClientService，未配置真实服务时返回 MOCK_RULE 演示结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingService {
    private final CameraBaseMapper cameraMapper;
    private final VideoProcessTaskMapper taskMapper;
    private final AiClientService aiClientService;
    private final ObjectMapper objectMapper;

    @Value("${app.storage.upload-dir:./uploads}")
    private String uploadDir;
    @Value("${app.video.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    public PageResult<VideoProcessTask> pageTasks(Long cameraId, long page, long size) {
        LambdaQueryWrapper<VideoProcessTask> wrapper = new LambdaQueryWrapper<>();
        if (cameraId != null) {
            wrapper.eq(VideoProcessTask::getCameraId, cameraId);
        }
        wrapper.orderByDesc(VideoProcessTask::getCreateTime).orderByDesc(VideoProcessTask::getId);
        Page<VideoProcessTask> result = taskMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    public VideoProcessTask captureSnapshot(Long cameraId) {
        Camera camera = requireCamera(cameraId);
        VideoProcessTask task = newTask(cameraId, "SNAPSHOT");
        Path snapshotDir = Path.of(uploadDir, "snapshots").toAbsolutePath().normalize();
        try {
            Files.createDirectories(snapshotDir);
            Path output = snapshotDir.resolve(task.getTaskNo() + ".jpg");
            boolean ffmpegReady = isFfmpegAvailable();
            if (ffmpegReady && hasStream(camera)) {
                boolean ok = runFfmpegSnapshot(camera.getStreamUrl(), output);
                if (ok && Files.exists(output) && Files.size(output) > 0) {
                    task.setStatus("SUCCESS");
                    task.setFramePath("/uploads/snapshots/" + output.getFileName());
                    task.setMessage("FFmpeg 实际切帧成功");
                    task.setFinishTime(LocalDateTime.now());
                    taskMapper.updateById(task);
                    updateCameraFrame(camera, task.getFramePath(), "ONLINE");
                    return task;
                }
            }
            // 降级：生成 SVG 占位帧
            Path svg = snapshotDir.resolve(task.getTaskNo() + ".svg");
            Files.writeString(svg, buildPlaceholderSvg(camera), StandardCharsets.UTF_8);
            task.setStatus("SUCCESS");
            task.setFramePath("/uploads/snapshots/" + svg.getFileName());
            task.setMessage(!ffmpegReady ? "未检测到 FFmpeg，已生成 SVG 占位帧"
                    : "流地址未配置或不可达，已生成 SVG 占位帧");
            task.setFinishTime(LocalDateTime.now());
            taskMapper.updateById(task);
            updateCameraFrame(camera, task.getFramePath(), camera.getStatus() == null ? "ONLINE" : camera.getStatus());
            return task;
        } catch (Exception ex) {
            task.setStatus("FAILED");
            task.setMessage("切帧失败：" + ex.getMessage());
            task.setFinishTime(LocalDateTime.now());
            taskMapper.updateById(task);
            return task;
        }
    }

    public VideoProcessTask analyzeCamera(Long cameraId) {
        Camera camera = requireCamera(cameraId);
        if (camera.getAiEnabled() != null && camera.getAiEnabled() == 0) {
            throw new BusinessException("该摄像头未启用 AI 识别");
        }
        VideoProcessTask snapshotTask = captureSnapshot(cameraId);
        VideoProcessTask task = newTask(cameraId, "FRAME_AI");
        try {
            String imageUrl = snapshotTask.getFramePath();
            Map<String, Object> result = aiClientService.analyze(camera.getCameraCode(), imageUrl);
            task.setStatus("SUCCESS");
            task.setFramePath(imageUrl);
            task.setAiResult(objectMapper.writeValueAsString(result));
            task.setMessage("图像帧分析完成，模式：" + result.get("mode"));
            task.setFinishTime(LocalDateTime.now());
            taskMapper.updateById(task);
            return task;
        } catch (Exception ex) {
            task.setStatus("FAILED");
            task.setMessage("AI 分析失败：" + ex.getMessage());
            task.setFinishTime(LocalDateTime.now());
            taskMapper.updateById(task);
            return task;
        }
    }

    public Map<String, Object> environment() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ffmpegPath", ffmpegPath);
        result.put("ffmpegAvailable", isFfmpegAvailable());
        result.put("uploadDir", Path.of(uploadDir).toAbsolutePath().normalize().toString());
        result.put("snapshotMode", isFfmpegAvailable() ? "FFMPEG_OR_PLACEHOLDER" : "SVG_PLACEHOLDER");
        result.put("pushMode", "RTMP_TO_NGINX_RTMP_OR_LOCAL_FILE");
        result.put("note", "未安装 FFmpeg 时不会伪报真实视频帧；系统生成带时间戳和说明的 SVG 占位帧。");
        return result;
    }

    private Camera requireCamera(Long id) {
        Camera camera = cameraMapper.selectById(id);
        if (camera == null) {
            throw new BusinessException(404, "摄像头不存在");
        }
        return camera;
    }

    private VideoProcessTask newTask(Long cameraId, String jobType) {
        LocalDateTime now = LocalDateTime.now();
        VideoProcessTask task = new VideoProcessTask();
        task.setTaskNo("VP" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        task.setCameraId(cameraId);
        task.setJobType(jobType);
        task.setStatus("PENDING");
        task.setCreateTime(now);
        taskMapper.insert(task);
        return task;
    }

    private boolean hasStream(Camera camera) {
        return camera.getStreamUrl() != null && !camera.getStreamUrl().isBlank();
    }

    public boolean isFfmpegAvailable() {
        try {
            Process process = new ProcessBuilder(ffmpegPath, "-version").redirectErrorStream(true).start();
            boolean finished = process.waitFor(2, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean runFfmpegSnapshot(String streamUrl, Path output) {
        try {
            Process process = new ProcessBuilder(
                    ffmpegPath, "-y", "-loglevel", "error",
                    "-ss", "00:00:01", "-i", streamUrl,
                    "-frames:v", "1", "-q:v", "2", output.toString())
                    .redirectErrorStream(true).start();
            boolean finished = process.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception ex) {
            log.warn("FFmpeg snapshot failed: {}", ex.getMessage());
            return false;
        }
    }

    private void updateCameraFrame(Camera camera, String path, String status) {
        camera.setSnapshotUrl(path);
        camera.setLastFrameTime(LocalDateTime.now());
        camera.setStatus(status);
        camera.setUpdateTime(LocalDateTime.now());
        cameraMapper.updateById(camera);
    }

    private String buildPlaceholderSvg(Camera camera) {
        String name = escapeXml(camera.getCameraName());
        String code = escapeXml(camera.getCameraCode());
        String url = escapeXml(camera.getStreamUrl() == null ? "未配置推流地址" : camera.getStreamUrl());
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="960" height="540" viewBox="0 0 960 540">
                  <defs>
                    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0%%" stop-color="#0f172a"/>
                      <stop offset="100%%" stop-color="#1e293b"/>
                    </linearGradient>
                  </defs>
                  <rect width="960" height="540" fill="url(#bg)"/>
                  <g stroke="#334155" stroke-width="1">
                    <path d="M0 135H960M0 270H960M0 405H960M240 0V540M480 0V540M720 0V540"/>
                  </g>
                  <rect x="40" y="40" width="880" height="460" rx="14" fill="none" stroke="#f59e0b" stroke-width="3" stroke-dasharray="14 10"/>
                  <text x="80" y="120" fill="#f8fafc" font-size="38" font-family="Microsoft YaHei, sans-serif" font-weight="bold">%s</text>
                  <text x="80" y="170" fill="#94a3b8" font-size="24" font-family="Consolas, monospace">%s</text>
                  <text x="80" y="270" fill="#fbbf24" font-size="30" font-family="Microsoft YaHei, sans-serif">视频占位帧 / 未接入真实视频流</text>
                  <text x="80" y="320" fill="#cbd5e1" font-size="22" font-family="Microsoft YaHei, sans-serif">流地址：%s</text>
                  <text x="80" y="370" fill="#cbd5e1" font-size="22" font-family="Microsoft YaHei, sans-serif">生成时间：%s</text>
                  <text x="80" y="455" fill="#64748b" font-size="18" font-family="Microsoft YaHei, sans-serif">安装 FFmpeg 并配置可达 RTSP/RTMP/本地视频后，将自动改用真实切帧</text>
                </svg>
                """.formatted(name, code, url, time);
    }

    private String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}