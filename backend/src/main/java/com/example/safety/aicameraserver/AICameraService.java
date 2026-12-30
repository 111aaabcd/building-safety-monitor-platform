package com.example.safety.aicameraserver;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.safety.camera.service.AiAlertService;
import com.example.safety.entity.camera.AIDetectionResult;
import com.example.safety.entity.camera.Camera;
import com.example.safety.mapper.CameraBaseMapper;
import com.example.safety.mapper.CameraMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 任务 3-2 / 3-3 监控视频图像处理与 AI 检测服务。
 *
 * 职责：
 * 1. 启动时加载启用且配置了推流地址、AI 监测类型的摄像头；
 * 2. 使用 CameraProcessTaskExecutor 异步拉流并按 5 秒间隔切帧；
 * 3. 根据拉流结果切换 liveCameras / failedCameras 并更新 device_camera 状态（演示帧源不改数据库状态）；
 * 4. 每 30 秒重试失败摄像头，最多连续重试 3 次；
 * 5. 摄像头新增/修改/删除时通过 updateCamera 同步启停线程；
 * 6. 将帧图片以 multipart/form-data 发送给 AI 检测服务，按“有效目标新增才新建报警”的合并策略写入 ai_alert，
 *    并调用 AiAlertService 生成带检测框的重绘图片。
 */
@Component
public class AICameraService {
    private static final Logger log = LoggerFactory.getLogger(AICameraService.class);

    @Autowired
    private CameraMapper cameraMapper;

    @Autowired
    private CameraBaseMapper legacyCameraMapper;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private AiAlertService aiAlertService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    @Qualifier("CameraProcessTaskExecutor")
    private ThreadPoolTaskExecutor cameraExecutor;

    /** AI 监测服务 URL（任务书字段名 camera.ai.baseUrl） */
    @Value("${camera.ai.baseUrl:http://127.0.0.1:8000/detect}")
    private String AI_CAMERA_URL;

    /** 直播服务器基础地址（任务书字段名 camera.live.baseUrl） */
    @Value("${camera.live.baseUrl:http://127.0.0.1:8068}")
    private String CAMERA_LIVE_URL;

    /** 是否启用视频处理服务（单元测试可关闭） */
    @Value("${camera.live.enabled:true}")
    private boolean enabled;

    /** 切帧间隔，默认 5000ms */
    @Value("${camera.live.interval-threshold-ms:5000}")
    private long intervalThreshold;

    /** 单次拉流最大连续重试次数 */
    @Value("${camera.live.max-retry-count:3}")
    private int maxRetryCount;

    /** 本机没有 JavaCV/FFmpeg 时是否使用合成演示帧（非真实直播流，不修改摄像头在线状态） */
    @Value("${camera.live.demo-fallback:true}")
    private boolean demoFallback;

    @Value("${app.video.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    /** AI 检测服务不可用时是否使用本地演示检测结果（会写日志明确标识非真实模型） */
    @Value("${camera.ai.mock-when-unavailable:true}")
    private boolean aiMockWhenUnavailable;

    /** 活跃摄像头 Map */
    private final Map<Long, Camera> liveCameras = new ConcurrentHashMap<>();
    /** 失败摄像头 Map，等待定时任务重试 */
    private final Map<Long, Camera> failedCameras = new ConcurrentHashMap<>();
    /** 摄像头线程 Map，管理摄像头生命周期，key 为摄像头 ID */
    private final Map<Long, Future<?>> futureMap = new ConcurrentHashMap<>();
    /** 线程代次：取消/更新/删除后旧线程的 finally 不再回写状态或队列 */
    private final Map<Long, Long> generationMap = new ConcurrentHashMap<>();
    private final AtomicLong generationSeq = new AtomicLong();
    /** 每个摄像头最近一次 AI 检测结果，用于报警合并判断 */
    private final Map<Long, List<AIDetectionResult>> aiDetectionResultMap = new ConcurrentHashMap<>();
    /** 演示检测计数器：让同一摄像头依次出现 1、2 个有效目标，便于演示报警合并/新增报警 */
    private final Map<Long, AtomicInteger> aiMockCounter = new ConcurrentHashMap<>();

    private Thread cameraServerThread;
    private volatile boolean shuttingDown;

    /**
     * 初始化摄像头服务。使用 ApplicationReadyEvent 而非 @PostConstruct，
     * 确保 DataInitializer 已完成种子数据写入后再查询 device_camera。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        if (!enabled) {
            log.info("摄像头视频处理服务已关闭（camera.live.enabled=false）");
            return;
        }
        cameraServerThread = new Thread(() -> {
            try {
                QueryWrapper<Camera> wrapper = new QueryWrapper<Camera>()
                        .eq("is_enable", "1")
                        .isNotNull("wvp_open_url")
                        .ne("wvp_open_url", "")
                        .isNotNull("ai_monitor_type")
                        .ne("ai_monitor_type", "");
                List<Camera> cameras = cameraMapper.selectList(wrapper);
                log.info("初始化摄像头视频处理服务，查询到待加载摄像头 {} 个", cameras.size());
                for (Camera camera : cameras) {
                    if (!isCameraCanUse(camera)) {
                        continue;
                    }
                    log.info("初始化摄像头，摄像头ID：{}，状态：{}，直播地址：{}",
                            camera.getId(), camera.getStatus(), resolveStreamUrl(camera));
                    startAICamera(camera);
                }
            } catch (Exception e) {
                log.error("初始化摄像头视频处理服务失败", e);
            }
        }, "ai-camera-init");
        cameraServerThread.setDaemon(true);
        cameraServerThread.start();
    }

    /**
     * 启动摄像头异步处理线程，返回 Future 并登记到 futureMap。
     */
    public Future<?> startAICamera(Camera camera) {
        if (!enabled || camera == null || camera.getId() == null) {
            return CompletableFuture.completedFuture(null);
        }
        Long cameraId = camera.getId();
        long generation = generationSeq.incrementAndGet();
        generationMap.put(cameraId, generation);
        CompletableFuture<Void> future = CompletableFuture.runAsync(
                () -> runCameraLoop(camera, generation), cameraExecutor);
        futureMap.put(cameraId, future);
        return future;
    }

    /**
     * 摄像头拉流主循环：持续拉流、按间隔切帧、调用 AI 检测、异常重试。
     */
    private void runCameraLoop(Camera camera, long generation) {
        Long cameraId = camera.getId();
        String streamUrl = resolveStreamUrl(camera);
        LiveFrameGrabber.Session session = null;
        long lastProcessTime = 0;
        int retryCount = 0;
        boolean persistentStatus = true;
        boolean simulationLogged = false;
        log.info("开始拉取直播流，摄像头ID：{}，URL：{}", cameraId, streamUrl);
        try {
            while (!shuttingDown && !Thread.currentThread().isInterrupted()) {
                if (!Objects.equals(generationMap.get(cameraId), generation)) {
                    log.info("摄像头线程已过期，停止拉流，摄像头ID：{}", cameraId);
                    break;
                }
                if (session == null) {
                    try {
                        session = LiveFrameGrabber.open(streamUrl, camera, ffmpegPath, demoFallback);
                        persistentStatus = session.persistentStatus();
                        log.info("摄像头拉流已建立，摄像头ID：{}，模式：{}", cameraId, session.mode());
                        if (session.mode() == LiveFrameGrabber.Mode.SIMULATION && !simulationLogged) {
                            simulationLogged = true;
                            log.warn("摄像头ID：{} 使用演示帧源（本机未检测到可用 JavaCV/FFmpeg，非真实直播流），"
                                    + "仅用于演示切帧、AI检测与报警重绘，不改写数据库在线状态", cameraId);
                        }
                    } catch (Exception e) {
                        retryCount++;
                        log.warn("打开直播流失败，摄像头ID：{}，第 {} 次重试：{}", cameraId, retryCount, e.getMessage());
                        if (retryCount > maxRetryCount) {
                            throw new CameraException("打开直播流失败超过最大重试次数，摄像头ID：" + cameraId, e);
                        }
                        sleepQuietly(1000);
                        continue;
                    }
                }

                if (session.continuous()) {
                    // JavaCV 模式：必须持续 grab 推进帧队列，仅每 5 秒处理一帧
                    BufferedImage image;
                    try {
                        image = session.grab();
                    } catch (Exception e) {
                        retryCount++;
                        log.warn("抓取视频帧异常，摄像头ID：{}，第 {} 次重试：{}", cameraId, retryCount, e.getMessage());
                        closeSession(session, cameraId);
                        session = null;
                        if (retryCount > maxRetryCount) {
                            throw new CameraException("抓取视频帧超过最大重试次数，摄像头ID：" + cameraId, e);
                        }
                        sleepQuietly(1000);
                        continue;
                    }
                    long now = System.currentTimeMillis();
                    if (image == null) {
                        if (now - lastProcessTime > intervalThreshold) {
                            retryCount++;
                            log.warn("JavaCV 截取到空帧，摄像头ID：{}，第 {} 次重试", cameraId, retryCount);
                            lastProcessTime = now;
                            if (retryCount > maxRetryCount) {
                                throw new CameraException("截取帧为空超过最大重试次数，摄像头ID：" + cameraId);
                            }
                        }
                        sleepQuietly(50);
                        continue;
                    }
                    if (lastProcessTime == 0 || now - lastProcessTime >= intervalThreshold) {
                        lastProcessTime = now;
                        retryCount = 0;
                        handleImage(camera, generation, image, persistentStatus);
                    }
                } else {
                    // FFmpeg / 演示帧源：按切帧间隔抓取
                    long now = System.currentTimeMillis();
                    if (lastProcessTime != 0 && now - lastProcessTime < intervalThreshold) {
                        sleepQuietly(Math.min(200, intervalThreshold - (now - lastProcessTime)));
                        continue;
                    }
                    BufferedImage image;
                    try {
                        image = session.grab();
                    } catch (Exception e) {
                        retryCount++;
                        log.warn("抓取视频帧异常，摄像头ID：{}，第 {} 次重试：{}", cameraId, retryCount, e.getMessage());
                        closeSession(session, cameraId);
                        session = null;
                        if (retryCount > maxRetryCount) {
                            throw new CameraException("抓取视频帧超过最大重试次数，摄像头ID：" + cameraId, e);
                        }
                        sleepQuietly(1000);
                        continue;
                    }
                    if (image == null) {
                        retryCount++;
                        log.warn("截取到图片为空，摄像头ID：{}，第 {} 次重试", cameraId, retryCount);
                        if (retryCount > maxRetryCount) {
                            throw new CameraException("截取帧为空超过最大重试次数，摄像头ID：" + cameraId);
                        }
                        sleepQuietly(1000);
                        continue;
                    }
                    lastProcessTime = System.currentTimeMillis();
                    retryCount = 0;
                    handleImage(camera, generation, image, persistentStatus);
                }
            }
        } catch (CameraException e) {
            log.error("处理摄像头直播流异常，摄像头ID：{}：{}", cameraId, e.getMessage());
        } catch (Throwable t) {
            log.error("摄像头视频处理线程异常，摄像头ID：{}", cameraId, t);
        } finally {
            closeSession(session, cameraId);
            if (Objects.equals(generationMap.get(cameraId), generation)) {
                log.info("摄像头线程已结束，摄像头ID：{}", cameraId);
                setStatus(camera, "0", persistentStatus);
                generationMap.remove(cameraId, generation);
                futureMap.remove(cameraId);
            } else {
                log.info("旧摄像头线程已结束（已被更新或删除替换），摄像头ID：{}", cameraId);
            }
        }
    }

    private void handleImage(Camera camera, long generation, BufferedImage image, boolean persistentStatus) {
        if (!Objects.equals(generationMap.get(camera.getId()), generation) || Thread.currentThread().isInterrupted()) {
            return;
        }
        if (persistentStatus) {
            setStatus(camera, "1", true);
        } else {
            // 演示帧源：只维护内存运行态，不伪造数据库在线状态
            liveCameras.put(camera.getId(), camera);
            failedCameras.remove(camera.getId());
        }
        try {
            sendImageToDetectionService(image, camera);
        } catch (Exception e) {
            // AI 服务异常不影响视频流在线状态，避免 AI 服务抖动导致摄像头被误判离线
            log.error("AI 检测处理异常，摄像头ID：{}，原因：{}", camera.getId(), e.getMessage());
        }
    }

    /**
     * 将图片以 multipart/form-data 发送给 AI 检测服务，并处理检测结果与报警合并。
     */
    void sendImageToDetectionService(BufferedImage image, Camera camera) {
        List<AIDetectionResult> detectionResults;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "jpg", baos)) {
                throw new java.io.IOException("ImageIO 无法将帧图片编码为 JPG");
            }
            byte[] imageBytes = baos.toByteArray();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("image", new ByteArrayResource(imageBytes) {
                @Override
                public String getFilename() {
                    return "frame.jpg";
                }
            });
            String[] types = camera.getAiMonitorType() == null ? new String[0] : camera.getAiMonitorType().split(",");
            for (String type : types) {
                String trimmed = type.trim();
                if (!trimmed.isEmpty()) {
                    body.add("type", trimmed);
                }
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(AI_CAMERA_URL, request, String.class);
            detectionResults = objectMapper.readValue(response.getBody(),
                    new TypeReference<List<AIDetectionResult>>() {
                    });
        } catch (Exception e) {
            log.error("请求 AI 检测服务失败，摄像头ID：{}，URL：{}，原因：{}",
                    camera.getId(), AI_CAMERA_URL, e.getMessage());
            if (!aiMockWhenUnavailable) {
                return;
            }
            detectionResults = buildMockDetectionResults(camera, image);
            log.warn("AI 检测服务不可用，摄像头ID：{} 使用本地演示检测结果（非真实模型，camera.ai.mock-when-unavailable=true）",
                    camera.getId());
        }
        processDetectionResults(camera, image, detectionResults);
    }

    /**
     * 报警合并策略：仅在有效目标新增时创建报警；结果不变或减少时只刷新缓存。
     */
    private void processDetectionResults(Camera camera, BufferedImage image, List<AIDetectionResult> detectionResults) {
        if (detectionResults == null) {
            return;
        }
        if (AIDetectionResult.isValidDetectionResult(detectionResults)) {
            List<AIDetectionResult> oldList = aiDetectionResultMap.get(camera.getId());
            if (AIDetectionResult.checkDetectionResult(oldList, detectionResults)) {
                aiAlertService.insertByCamera(detectionResults, camera, image);
            } else {
                log.debug("检测到有效目标但数量未新增，合并本次结果不重复报警，摄像头ID：{}", camera.getId());
            }
        }
        aiDetectionResultMap.put(camera.getId(), detectionResults);
    }

    /**
     * 本地演示检测结果：第一次 1 个有效目标、第二次 2 个有效目标，之后保持 2 个，
     * 用于在没有真实 AI 模型时演示“首次报警 / 未新增不重复报警 / 数量增加再报警”。
     */
    private List<AIDetectionResult> buildMockDetectionResults(Camera camera, BufferedImage image) {
        int callCount = aiMockCounter.computeIfAbsent(camera.getId(), key -> new AtomicInteger()).incrementAndGet();
        int validCount = callCount <= 1 ? 1 : 2;
        int width = image != null ? image.getWidth() : 1280;
        int height = image != null ? image.getHeight() : 720;
        List<AIDetectionResult> results = new ArrayList<>();
        String[] types = camera.getAiMonitorType() == null ? new String[]{"1"} : camera.getAiMonitorType().split(",");
        boolean first = true;
        for (String typeText : types) {
            String trimmed = typeText.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int type;
            try {
                type = Integer.parseInt(trimmed);
            } catch (NumberFormatException e) {
                continue;
            }
            int count = first ? validCount : 0;
            List<AIDetectionResult.DetectionBox> boxes = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                double x1 = (0.16 + i * 0.30) * width;
                double y1 = (0.42 - i * 0.03) * height;
                AIDetectionResult.DetectionBox box = new AIDetectionResult.DetectionBox();
                box.setX1(x1);
                box.setY1(y1);
                box.setX2(x1 + 0.14 * width);
                box.setY2(y1 + 0.32 * height);
                box.setConfidence(i == 0 ? 0.88 : 0.81);
                boxes.add(box);
            }
            results.add(new AIDetectionResult()
                    .setType(type)
                    .setTotalObjects(Math.max(1, count))
                    .setValidCount(count)
                    .setBoxes(boxes));
            first = false;
        }
        return results;
    }

    /**
     * 设置摄像头上下线状态。persistent=true 时同步更新 device_camera 与旧 camera 表；
     * 演示帧源 persistent=false，只维护 liveCameras/failedCameras 内存状态。
     */
    private void setStatus(Camera camera, String status, boolean persistent) {
        Long cameraId = camera.getId();
        if (persistent && !Objects.equals(status, camera.getStatus())) {
            camera.setStatus(status);
            try {
                cameraMapper.updateById(camera);
                syncLegacyStatus(camera, status);
                log.info("更新摄像头状态，摄像头ID：{}，新状态：{}", cameraId, status);
            } catch (Exception e) {
                log.error("更新摄像头状态失败，摄像头ID：{}", cameraId, e);
            }
        }
        if ("1".equals(status)) {
            liveCameras.put(cameraId, camera);
            failedCameras.remove(cameraId);
        } else {
            liveCameras.remove(cameraId);
            failedCameras.put(cameraId, camera);
        }
    }

    private void syncLegacyStatus(Camera camera, String status) {
        if (camera.getAssetId() == null) {
            return;
        }
        try {
            com.example.safety.entity.Camera legacy = legacyCameraMapper.selectOne(
                    new LambdaQueryWrapper<com.example.safety.entity.Camera>()
                            .eq(com.example.safety.entity.Camera::getDeviceId, camera.getAssetId()));
            if (legacy != null) {
                legacy.setStatus("1".equals(status) ? "ONLINE" : "OFFLINE");
                legacy.setUpdateTime(LocalDateTime.now());
                if ("1".equals(status)) {
                    legacy.setLastFrameTime(LocalDateTime.now());
                }
                legacyCameraMapper.updateById(legacy);
            }
        } catch (Exception e) {
            log.warn("同步旧版摄像头状态失败，摄像头ID：{}：{}", camera.getId(), e.getMessage());
        }
    }

    /**
     * 定时任务，每 30 秒尝试重新启动失败的摄像头。
     */
    @Scheduled(fixedRateString = "${camera.live.retry-interval-ms:30000}")
    public void reloadFailedCameras() {
        if (!enabled || shuttingDown) {
            return;
        }
        List<Camera> snapshot = new ArrayList<>(failedCameras.values());
        if (!snapshot.isEmpty()) {
            log.info("定时任务，重新启动失败的摄像头,共有 {}个摄像头待尝试重启", snapshot.size());
        }
        for (Camera camera : snapshot) {
            if (!isCameraCanUse(camera)) {
                failedCameras.remove(camera.getId(), camera);
                continue;
            }
            Future<?> existing = futureMap.get(camera.getId());
            if (existing != null && !existing.isDone()) {
                continue;
            }
            failedCameras.remove(camera.getId(), camera);
            startAICamera(camera);
        }
    }

    /**
     * 摄像头增删改时同步视频处理服务。
     * 操作类型会根据操作前后摄像头是否可用自动校正为 ADD / UPDATE / DELETE。
     */
    public void updateCamera(Camera camera, UpdateOperationEnum operationEnum) {
        if (!enabled || camera == null || camera.getId() == null) {
            return;
        }
        Long cameraId = camera.getId();
        boolean isBeforeValid = liveCameras.containsKey(cameraId) || failedCameras.containsKey(cameraId);
        boolean isAfterValid = isCameraCanUse(camera);
        if (!isBeforeValid && isAfterValid) {
            operationEnum = UpdateOperationEnum.ADD;
        } else if (isBeforeValid && !isAfterValid) {
            operationEnum = UpdateOperationEnum.DELETE;
        } else if (!isBeforeValid && !isAfterValid) {
            return;
        }
        if (operationEnum == null) {
            operationEnum = UpdateOperationEnum.UPDATE;
        }

        if (operationEnum == UpdateOperationEnum.ADD) {
            if (isCameraCanUse(camera)) {
                // 加入失败队列，由 30 秒定时任务启动，避免在事务提交前直接拉流
                failedCameras.put(cameraId, camera);
            }
            log.info("摄像头新增，在下次重启摄像头时生效，摄像头ID：{}", cameraId);
        } else if (operationEnum == UpdateOperationEnum.UPDATE) {
            invalidateAndCancel(cameraId);
            liveCameras.remove(cameraId);
            aiDetectionResultMap.remove(cameraId);
            aiMockCounter.remove(cameraId);
            failedCameras.put(cameraId, camera);
            log.info("摄像头更新，在下次重启摄像头时生效，摄像头ID：{}", cameraId);
        } else if (operationEnum == UpdateOperationEnum.DELETE) {
            invalidateAndCancel(cameraId);
            liveCameras.remove(cameraId);
            failedCameras.remove(cameraId);
            aiDetectionResultMap.remove(cameraId);
            aiMockCounter.remove(cameraId);
            log.info("摄像头删除，已停止视频处理线程，摄像头ID：{}", cameraId);
        }
    }

    private void invalidateAndCancel(Long cameraId) {
        generationMap.remove(cameraId);
        Future<?> future = futureMap.remove(cameraId);
        if (future != null) {
            future.cancel(true);
        }
    }

    /**
     * 检查摄像头是否可以进行 AI 监测功能：启用状态=1，AI 检测类型非空，直播流地址非空。
     */
    public Boolean isCameraCanUse(Camera camera) {
        return camera != null
                && "1".equals(camera.getIsEnable())
                && StringUtils.hasText(camera.getAiMonitorType())
                && StringUtils.hasText(camera.getWvpOpenUrl());
    }

    /**
     * 解析直播流地址：wvpOpenUrl 已是完整 URL 时直接使用；否则与 camera.live.baseUrl 拼接。
     */
    public String resolveStreamUrl(Camera camera) {
        String raw = camera == null || camera.getWvpOpenUrl() == null ? "" : camera.getWvpOpenUrl().trim();
        if (raw.isEmpty()) {
            return "";
        }
        if (raw.startsWith("http://") || raw.startsWith("https://")
                || raw.startsWith("rtsp://") || raw.startsWith("rtmp://") || raw.startsWith("demo://")) {
            return raw;
        }
        String base = CAMERA_LIVE_URL == null ? "" : CAMERA_LIVE_URL.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (raw.contains(".m3u8")) {
            return base + (raw.startsWith("/") ? raw : "/" + raw);
        }
        String path = raw.startsWith("/") ? raw : "/" + raw;
        if (path.endsWith("/")) {
            return base + path + "index.m3u8";
        }
        return base + path + "/index.m3u8";
    }

    public Map<Long, Camera> getLiveCameras() {
        return new ConcurrentHashMap<>(liveCameras);
    }

    public Map<Long, Camera> getFailedCameras() {
        return new ConcurrentHashMap<>(failedCameras);
    }

    public Map<Long, Future<?>> getFutureMap() {
        return new ConcurrentHashMap<>(futureMap);
    }

    private void closeSession(LiveFrameGrabber.Session session, Long cameraId) {
        if (session == null) {
            return;
        }
        try {
            session.close();
            log.info("摄像头流抓取器已关闭，摄像头ID：{}", cameraId);
        } catch (Exception e) {
            log.error("关闭抓取器失败，摄像头ID：{}", cameraId, e);
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(Math.max(1, millis));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void shutdown() {
        shuttingDown = true;
        // 先清空代次，避免关闭过程中旧线程的 finally 再写数据库状态
        generationMap.clear();
        futureMap.values().forEach(future -> future.cancel(true));
        futureMap.clear();
        liveCameras.clear();
        failedCameras.clear();
        log.info("摄像头视频处理服务已停止");
    }
}