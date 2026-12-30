package com.example.safety.tcp;

import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务 5-4：TCP 设备连接登记表。
 * 设备通过心跳（HEARTBEAT|设备编码）或 properties 报文（code=设备编码）上线时登记其 Netty Channel，
 * 喷淋联动/喷淋任务调度按喷淋设备编码取回连接并下发控制指令。
 */
@Slf4j
@Component
public class TcpDeviceChannelRegistry {
    private final Map<String, Channel> channelsByCode = new ConcurrentHashMap<>();
    private final Map<ChannelId, String> codeByChannel = new ConcurrentHashMap<>();

    public void register(String deviceCode, Channel channel) {
        if (deviceCode == null || deviceCode.isBlank() || channel == null) {
            return;
        }
        String code = deviceCode.trim();
        Channel previous = channelsByCode.put(code, channel);
        codeByChannel.put(channel.id(), code);
        if (previous != null && previous != channel && previous.id() != channel.id()) {
            codeByChannel.remove(previous.id(), code);
        }
        log.debug("TCP 设备登记成功：{}", code);
    }

    public void unregister(Channel channel) {
        if (channel == null) {
            return;
        }
        String code = codeByChannel.remove(channel.id());
        if (code != null) {
            channelsByCode.remove(code, channel);
            log.debug("TCP 设备连接断开：{}", code);
        }
    }

    public boolean isOnline(String deviceCode) {
        if (deviceCode == null) {
            return false;
        }
        Channel channel = channelsByCode.get(deviceCode.trim());
        return channel != null && channel.isActive();
    }

    /**
     * 向指定编码的设备发送一行文本指令（自动补换行），设备不在线时返回 false。
     */
    public boolean send(String deviceCode, String payload) {
        if (deviceCode == null || payload == null) {
            return false;
        }
        Channel channel = channelsByCode.get(deviceCode.trim());
        if (channel == null || !channel.isActive()) {
            return false;
        }
        try {
            String line = payload.endsWith("\n") ? payload : payload + "\n";
            channel.writeAndFlush(line);
            return true;
        } catch (Exception ex) {
            log.warn("向设备 {} 下发 TCP 指令失败：{}", deviceCode, ex.getMessage());
            return false;
        }
    }

    public int onlineCount() {
        int count = 0;
        for (Channel channel : channelsByCode.values()) {
            if (channel.isActive()) {
                count++;
            }
        }
        return count;
    }
}