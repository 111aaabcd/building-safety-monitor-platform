package com.example.safety.tcp;

import com.example.safety.common.BusinessException;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.dto.IngestResult;
import com.example.safety.dto.MonitorDataReq;
import com.example.safety.service.DeviceService;
import com.example.safety.service.MonitorDataService;
import com.example.safety.tcp.handle.ElevatorInfoDataProcessHandle;
import com.example.safety.tcp.handle.EnvironmentDataProcessHandle;
import com.example.safety.tcp.handle.TowerDataProcessHandle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.DelimiterBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.util.CharsetUtil;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Netty TCP 设备接入服务器：默认监听 9099，按换行切包，解析设备心跳与监测数据。
 * 可通过 app.tcp.enabled=false 关闭，或修改 app.tcp.port 换端口。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NettyTcpServer {
    private final DeviceMessageParser messageParser;
    private final MonitorDataService monitorDataService;
    private final DeviceService deviceService;
    private final ObjectMapper objectMapper;
    private final TowerDataProcessHandle towerDataProcessHandle;
    private final ElevatorInfoDataProcessHandle elevatorInfoDataProcessHandle;
    private final EnvironmentDataProcessHandle environmentDataProcessHandle;
    private final TcpDeviceChannelRegistry tcpDeviceChannelRegistry;

    @Value("${app.tcp.enabled:true}")
    private boolean enabled;
    @Value("${app.tcp.port:9099}")
    private int port;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!enabled) {
            log.info("Netty TCP server disabled by config");
            return;
        }
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup(2);
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ByteBuf delimiter = Unpooled.copiedBuffer("\n", StandardCharsets.UTF_8);
                            ch.pipeline()
                                    .addLast(new DelimiterBasedFrameDecoder(4096, delimiter))
                                    .addLast(new StringDecoder(CharsetUtil.UTF_8))
                                    .addLast(new StringEncoder(CharsetUtil.UTF_8))
                                    .addLast(new DeviceMessageHandler());
                        }
                    });
            serverChannel = bootstrap.bind(port).sync().channel();
            log.info("Netty TCP server started on port {}", port);
        } catch (Exception ex) {
            log.error("Netty TCP server failed to start on port {}: {}", port, ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        if (serverChannel != null) {
            serverChannel.close();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
    }

    @ChannelHandler.Sharable
    private class DeviceMessageHandler extends SimpleChannelInboundHandler<String> {
        @Override
        protected void channelRead0(ChannelHandlerContext ctx, String msg) {
            String reply;
            try {
                // 任务 4-2/4-3：设备上报 JSON 含 properties 字段时按塔吊/升降机专用处理器分发
                if (msg != null && msg.trim().startsWith("{")) {
                    JsonNode node = parseJsonOrNull(msg.trim());
                    if (node != null && node.has("properties")) {
                        ctx.writeAndFlush(handleBuildReport(node, ctx.channel()));
                        return;
                    }
                }
                TcpMessage message = messageParser.parse(msg);
                if ("HEARTBEAT".equals(message.type())) {
                    // 任务 5-4：心跳报文登记设备 TCP 连接，供喷淋设备控制指令下发
                    tcpDeviceChannelRegistry.register(message.deviceCode(), ctx.channel());
                    deviceService.markOnline(message.deviceCode(), "TCP", "TCP 心跳");
                    reply = "OK|HEARTBEAT|" + message.deviceCode() + "\n";
                } else {
                    tcpDeviceChannelRegistry.register(message.deviceCode(), ctx.channel());
                    MonitorDataReq req = new MonitorDataReq();
                    req.setDeviceCode(message.deviceCode());
                    req.setPointCode(message.pointCode());
                    req.setMetricCode(message.metricCode());
                    req.setValue(message.value());
                    IngestResult result = monitorDataService.ingest(req, message.rawMessage());
                    if (!result.alarmTriggered()) {
                        reply = "OK|DATA|NORMAL|" + result.data().getId() + "\n";
                    } else {
                        reply = "OK|DATA|ALARM|" + result.alarm().getAlarmNo()
                                + "|" + (result.merged() ? "MERGED" : "CREATED") + "\n";
                    }
                }
            } catch (BusinessException ex) {
                reply = "ERROR|" + ex.getMessage() + "\n";
            } catch (Exception ex) {
                log.error("TCP message handling error", ex);
                reply = "ERROR|服务器处理失败\n";
            }
            ctx.writeAndFlush(reply);
        }

        private JsonNode parseJsonOrNull(String text) {
            try {
                return objectMapper.readTree(text);
            } catch (Exception ex) {
                return null;
            }
        }

        /**
         * 任务 4-2/4-3 设备数据报文：{"id":"...","code":"设备对接码","properties":{...}}。
         * 兼容以换行分包的现有 TCP 协议，响应为 JSON + 换行。
         */
        private String handleBuildReport(JsonNode node, Channel channel) {
            try {
                if (!node.hasNonNull("id") || node.get("id").asText().trim().isEmpty()) {
                    throw new IllegalArgumentException("设备ID不能为空");
                }
                if (!node.has("properties") || node.get("properties").isNull() || !node.get("properties").isObject()
                        || node.get("properties").isEmpty()) {
                    throw new IllegalArgumentException("设备属性不能为空");
                }
                DeviceReportDTO reportDTO = objectMapper.treeToValue(node, DeviceReportDTO.class);
                if (reportDTO.getCode() == null || reportDTO.getCode().isBlank()) {
                    throw new IllegalArgumentException("设备编码不能为空");
                }
                // 任务 5-4：登记设备 TCP 连接（喷淋设备可由此接收控制指令）
                tcpDeviceChannelRegistry.register(reportDTO.getCode(), channel);
                if (towerDataProcessHandle.contains(reportDTO.getCode())) {
                    towerDataProcessHandle.processData(reportDTO);
                } else if (elevatorInfoDataProcessHandle.contains(reportDTO.getCode())) {
                    elevatorInfoDataProcessHandle.processData(reportDTO);
                } else {
                    // 任务 5-2：环境监测数据按 properties 键（监测点编码）入库、报警判断并触发喷淋联动
                    environmentDataProcessHandle.processData(reportDTO);
                    log.debug("TCP 设备报文交由环境数据处理句柄处理：{}", reportDTO.getCode());
                }
                return String.format("{\"status\":\"success\", \"message\":\"数据已接收\", \"timestamp\":%d}\n",
                        System.currentTimeMillis());
            } catch (JsonProcessingException ex) {
                log.error("设备数据报文解析失败", ex);
                return "{\"status\":\"error\", \"message\":\"数据格式错误\"}\n";
            } catch (IllegalArgumentException ex) {
                return String.format("{\"status\":\"error\", \"message\":\"%s\"}\n", ex.getMessage());
            } catch (Exception ex) {
                log.error("设备数据处理异常", ex);
                return "{\"status\":\"error\", \"message\":\"服务器处理失败\"}\n";
            }
        }

        @Override
        public void channelInactive(ChannelHandlerContext ctx) throws Exception {
            tcpDeviceChannelRegistry.unregister(ctx.channel());
            super.channelInactive(ctx);
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            log.warn("TCP connection exception: {}", cause.getMessage());
            tcpDeviceChannelRegistry.unregister(ctx.channel());
            ctx.close();
        }
    }
}