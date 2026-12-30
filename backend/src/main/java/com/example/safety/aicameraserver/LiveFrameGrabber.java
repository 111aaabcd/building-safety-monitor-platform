package com.example.safety.aicameraserver;

import com.example.safety.entity.camera.Camera;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 直播帧抓取适配器：
 * 1) 优先通过反射调用 JavaCV FFmpegFrameGrabber（可配合 Maven -Pjavacv profile 使用）；
 * 2) 未引入 JavaCV 但本机有 ffmpeg 命令行时，调用 ffmpeg 从 HLS/RTMP 流抓取单帧；
 * 3) 都没有且开启演示兜底时，生成合成工地画面，用于本地验证切帧、AI 报警与图片重绘流程。
 * 演示帧不是真实摄像头画面，也不会修改数据库中的摄像头在线状态。
 */
public final class LiveFrameGrabber {
    private static final Logger log = LoggerFactory.getLogger(LiveFrameGrabber.class);
    private static final Map<String, Boolean> FFMPEG_CACHE = new ConcurrentHashMap<>();

    private LiveFrameGrabber() {
    }

    public enum Mode {
        JAVACV,
        FFMPEG,
        SIMULATION
    }

    public interface Session extends AutoCloseable {
        BufferedImage grab() throws Exception;

        Mode mode();

        /** 只有真实拉流（JavaCV/FFmpeg）才更新数据库中的摄像头在线状态 */
        default boolean persistentStatus() {
            return mode() != Mode.SIMULATION;
        }

        /** JavaCV 模式需要持续 grab 以推进直播帧队列；其他模式按间隔抓取 */
        default boolean continuous() {
            return mode() == Mode.JAVACV;
        }

        @Override
        default void close() {
        }
    }

    public static boolean isJavaCvAvailable() {
        try {
            Class.forName("org.bytedeco.javacv.FFmpegFrameGrabber");
            Class.forName("org.bytedeco.javacv.Java2DFrameConverter");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isFfmpegAvailable(String ffmpegPath) {
        String cmd = ffmpegPath == null || ffmpegPath.isBlank() ? "ffmpeg" : ffmpegPath.trim();
        return FFMPEG_CACHE.computeIfAbsent(cmd, key -> {
            if (key.contains("/") || key.contains("\\")) {
                Path path = Path.of(key);
                if (!Files.isRegularFile(path)) {
                    return false;
                }
            }
            try {
                Process process = new ProcessBuilder(key, "-version")
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .start();
                boolean finished = process.waitFor(3, TimeUnit.SECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    return false;
                }
                return process.exitValue() == 0;
            } catch (Exception e) {
                return false;
            }
        });
    }

    public static Session open(String streamUrl, Camera camera, String ffmpegPath, boolean demoFallback) {
        if (streamUrl != null && streamUrl.startsWith("demo://")) {
            return new SimulationSession(camera);
        }
        if (isJavaCvAvailable()) {
            try {
                return JavaCvSession.open(streamUrl);
            } catch (Exception e) {
                throw new CameraException("JavaCV 打开直播流失败：" + e.getMessage(), e);
            }
        }
        if (isFfmpegAvailable(ffmpegPath)) {
            return new FfmpegSession(ffmpegPath, streamUrl);
        }
        if (demoFallback) {
            return new SimulationSession(camera);
        }
        throw new CameraException("本机未安装 JavaCV 或 FFmpeg，无法拉取直播流：" + streamUrl);
    }

    /**
     * 反射封装 JavaCV FFmpegFrameGrabber / Java2DFrameConverter，避免默认构建强依赖大型原生包。
     */
    private static final class JavaCvSession implements Session {
        private final Object grabber;
        private final Object converter;
        private final Method grabMethod;
        private final Method convertMethod;
        private final Field imageField;

        private JavaCvSession(Object grabber, Object converter, Method grabMethod, Method convertMethod, Field imageField) {
            this.grabber = grabber;
            this.converter = converter;
            this.grabMethod = grabMethod;
            this.convertMethod = convertMethod;
            this.imageField = imageField;
        }

        static JavaCvSession open(String streamUrl) throws Exception {
            Class<?> grabberClass = Class.forName("org.bytedeco.javacv.FFmpegFrameGrabber");
            Object grabber = grabberClass.getConstructor(String.class).newInstance(streamUrl);
            invokeIfPresent(grabber, "setOption", "rtsp_transport", "tcp");
            invokeIfPresent(grabber, "setFormat", "hls");
            invokeIfPresent(grabber, "setTimeout", 1000);
            invokeIfPresent(grabber, "start");

            Class<?> frameClass = Class.forName("org.bytedeco.javacv.Frame");
            Class<?> converterClass = Class.forName("org.bytedeco.javacv.Java2DFrameConverter");
            Object converter = converterClass.getConstructor().newInstance();
            Method grabMethod = grabberClass.getMethod("grab");
            Method convertMethod = null;
            for (Method method : converterClass.getMethods()) {
                if ("convert".equals(method.getName()) && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isAssignableFrom(frameClass)) {
                    convertMethod = method;
                    break;
                }
            }
            if (convertMethod == null) {
                throw new NoSuchMethodException("Java2DFrameConverter.convert(Frame)");
            }
            Field imageField = frameClass.getField("image");
            return new JavaCvSession(grabber, converter, grabMethod, convertMethod, imageField);
        }

        @Override
        public BufferedImage grab() throws Exception {
            Object frame = grabMethod.invoke(grabber);
            if (frame == null) {
                return null;
            }
            Object image = imageField.get(frame);
            if (image == null) {
                return null;
            }
            return (BufferedImage) convertMethod.invoke(converter, frame);
        }

        @Override
        public Mode mode() {
            return Mode.JAVACV;
        }

        @Override
        public void close() {
            invokeIfPresent(grabber, "stop");
            invokeIfPresent(grabber, "release");
        }

        private static Object invokeIfPresent(Object target, String name, Object... args) {
            for (Method method : target.getClass().getMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != args.length) {
                    continue;
                }
                try {
                    Class<?>[] types = method.getParameterTypes();
                    Object[] converted = new Object[args.length];
                    for (int i = 0; i < args.length; i++) {
                        converted[i] = coerce(types[i], args[i]);
                    }
                    method.setAccessible(true);
                    return method.invoke(target, converted);
                } catch (Exception ignored) {
                    // 尝试下一个重载
                }
            }
            return null;
        }

        private static Object coerce(Class<?> type, Object value) {
            if (value == null) {
                return null;
            }
            if (type == String.class) {
                return value.toString();
            }
            if (type == int.class || type == Integer.class) {
                return value instanceof Number n ? n.intValue() : Integer.parseInt(value.toString());
            }
            if (type == long.class || type == Long.class) {
                return value instanceof Number n ? n.longValue() : Long.parseLong(value.toString());
            }
            if (type == double.class || type == Double.class) {
                return value instanceof Number n ? n.doubleValue() : Double.parseDouble(value.toString());
            }
            return value;
        }
    }

    /**
     * 外部 ffmpeg 命令行抓帧：每次抓取当前流的一帧 JPG。
     */
    private static final class FfmpegSession implements Session {
        private final String ffmpegPath;
        private final String streamUrl;

        private FfmpegSession(String ffmpegPath, String streamUrl) {
            this.ffmpegPath = ffmpegPath == null || ffmpegPath.isBlank() ? "ffmpeg" : ffmpegPath.trim();
            this.streamUrl = streamUrl;
        }

        @Override
        public BufferedImage grab() throws Exception {
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpegPath, "-y", "-loglevel", "error",
                    "-i", streamUrl,
                    "-frames:v", "1",
                    "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "2", "-"
            );
            Process process = pb.start();
            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            StringBuilder stderr = new StringBuilder();
            Thread outReader = new Thread(() -> copy(process.getInputStream(), stdout), "ffmpeg-stdout");
            Thread errReader = new Thread(() -> {
                try (InputStream in = process.getErrorStream()) {
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = in.read(buf)) >= 0 && stderr.length() < 2000) {
                        stderr.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                    }
                } catch (IOException ignored) {
                }
            }, "ffmpeg-stderr");
            outReader.setDaemon(true);
            errReader.setDaemon(true);
            outReader.start();
            errReader.start();
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IOException("FFmpeg 抓帧超时：" + streamUrl);
            }
            outReader.join(2000);
            errReader.join(1000);
            byte[] bytes = stdout.toByteArray();
            if (process.exitValue() != 0 || bytes.length == 0) {
                throw new IOException("FFmpeg 抓帧失败(exit=" + process.exitValue() + ")：" + stderr.toString().trim());
            }
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IOException("FFmpeg 输出无法解码为图片：" + streamUrl);
            }
            return image;
        }

        private static void copy(InputStream in, ByteArrayOutputStream out) {
            try (InputStream input = in) {
                input.transferTo(out);
            } catch (IOException ignored) {
            }
        }

        @Override
        public Mode mode() {
            return Mode.FFMPEG;
        }
    }

    /**
     * 演示帧源：生成可辨识的工地合成画面，仅用于没有推流/没有 FFmpeg 环境时验证代码流程。
     */
    private static final class SimulationSession implements Session {
        private final int cameraId;
        private final AtomicLong seq = new AtomicLong();

        private SimulationSession(Camera camera) {
            this.cameraId = camera != null && camera.getId() != null ? camera.getId().intValue() : 0;
        }

        @Override
        public BufferedImage grab() {
            long index = seq.incrementAndGet();
            int width = 1280;
            int height = 720;
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // 天空
                g.setPaint(new GradientPaint(0, 0, new Color(126, 178, 226), 0, height * 0.6f, new Color(214, 232, 246)));
                g.fillRect(0, 0, width, height);
                // 地面
                g.setColor(new Color(104, 108, 112));
                g.fillRect(0, (int) (height * 0.68), width, (int) (height * 0.32));
                g.setColor(new Color(132, 136, 140));
                g.fillRect(0, (int) (height * 0.68), width, 8);
                // 远处楼体
                g.setColor(new Color(170, 174, 178));
                g.fillRect(120, 230, 220, 260);
                g.setColor(new Color(198, 202, 206));
                g.fillRect(390, 170, 260, 320);
                g.setColor(new Color(142, 148, 154));
                g.fillRect(720, 260, 210, 230);
                // 窗格
                g.setColor(new Color(92, 112, 132));
                for (int bx : new int[]{140, 240, 420, 540, 740}) {
                    for (int by = 200; by < 470; by += 52) {
                        if (bx == 420 && by < 280) {
                            continue;
                        }
                        g.drawRect(bx, by, 46, 30);
                    }
                }
                // 塔吊
                g.setColor(new Color(230, 170, 40));
                g.setStroke(new BasicStroke(8));
                g.drawLine(1010, 475, 1010, 105);
                g.drawLine(790, 130, 1240, 130);
                g.drawLine(1010, 105, 830, 130);
                g.drawLine(1010, 105, 1210, 130);
                g.setStroke(new BasicStroke(3));
                g.drawLine(1150, 130, 1150, 265);
                g.setColor(new Color(60, 60, 60));
                g.fillRect(1132, 265, 36, 22);
                // 脚手架
                g.setColor(new Color(70, 120, 180));
                g.setStroke(new BasicStroke(4));
                for (int x = 430; x <= 610; x += 36) {
                    g.drawLine(x, 300, x, 490);
                }
                for (int y = 300; y <= 490; y += 38) {
                    g.drawLine(430, y, 610, y);
                }
                // 施工人员剪影（位置随帧号轻微移动）
                int shift = (int) ((index * 11) % 90);
                drawWorker(g, 250 + shift, 470, new Color(38, 52, 78), true);
                drawWorker(g, 610 + shift / 2, 486, new Color(178, 54, 44), false);
                // 安全锥
                g.setColor(new Color(240, 90, 30));
                int[] xs = {80, 140, 940, 1090};
                for (int x : xs) {
                    g.fillPolygon(new int[]{x, x + 20, x + 40}, new int[]{540, 490, 540}, 3);
                }
                // 水印
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
                g.setColor(new Color(255, 255, 255, 220));
                g.fillRoundRect(24, 24, 520, 68, 12, 12);
                g.setColor(new Color(30, 40, 52));
                g.drawString("DEMO CAM-" + cameraId + "  (simulated frame)", 40, 56);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
                g.drawString(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), 40, 80);
            } finally {
                g.dispose();
            }
            log.debug("生成演示帧，摄像头ID：{}，帧序号：{}", cameraId, index);
            return image;
        }

        private void drawWorker(Graphics2D g, int x, int y, Color clothes, boolean helmet) {
            g.setColor(clothes);
            g.fillOval(x, y - 70, 34, 34);
            g.fillRoundRect(x - 4, y - 38, 42, 62, 10, 10);
            g.setColor(new Color(35, 35, 40));
            g.fillRect(x, y + 20, 12, 42);
            g.fillRect(x + 22, y + 20, 12, 42);
            if (helmet) {
                g.setColor(new Color(245, 205, 40));
                g.fillArc(x - 2, y - 82, 38, 32, 0, 180);
            }
        }

        @Override
        public Mode mode() {
            return Mode.SIMULATION;
        }
    }
}