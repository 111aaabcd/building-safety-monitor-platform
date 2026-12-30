package com.example.safety.tcp;

import com.example.safety.common.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 设备 TCP 报文解析器，支持两种格式：
 * 1) 文本：DATA|设备编码|指标编码|数值  或  DATA|设备编码|监测点编码|指标编码|数值
 *          HEARTBEAT|设备编码
 * 2) JSON：{"deviceCode":"DEV-ENV-001","pointCode":"PT-...","metricCode":"PM10","value":88.5}
 */
@Component
@RequiredArgsConstructor
public class DeviceMessageParser {
    private final ObjectMapper objectMapper;

    public TcpMessage parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("空报文");
        }
        String text = raw.trim();
        if (text.startsWith("{")) {
            return parseJson(text);
        }
        String[] parts = text.split("\\|");
        String type = parts[0].trim().toUpperCase();
        if ("HEARTBEAT".equals(type) || "ONLINE".equals(type)) {
            if (parts.length < 2 || parts[1].isBlank()) {
                throw new BusinessException("心跳报文缺少设备编码");
            }
            return new TcpMessage("HEARTBEAT", parts[1].trim(), null, null, null, text);
        }
        if (!"DATA".equals(type)) {
            throw new BusinessException("不支持的报文类型：" + type);
        }
        if (parts.length == 4) {
            return new TcpMessage("DATA", parts[1].trim(), null, parts[2].trim(),
                    parseValue(parts[3].trim()), text);
        }
        if (parts.length >= 5) {
            return new TcpMessage("DATA", parts[1].trim(), parts[2].trim(), parts[3].trim(),
                    parseValue(parts[4].trim()), text);
        }
        throw new BusinessException("DATA 报文格式错误，应为 DATA|设备编码|指标编码|数值");
    }

    private TcpMessage parseJson(String text) {
        try {
            JsonNode node = objectMapper.readTree(text);
            String type = node.hasNonNull("type") ? node.get("type").asText().toUpperCase() : "DATA";
            String deviceCode = node.hasNonNull("deviceCode") ? node.get("deviceCode").asText() : null;
            if (deviceCode == null || deviceCode.isBlank()) {
                throw new BusinessException("JSON 报文缺少 deviceCode");
            }
            if ("HEARTBEAT".equals(type)) {
                return new TcpMessage("HEARTBEAT", deviceCode, null, null, null, text);
            }
            String pointCode = node.hasNonNull("pointCode") ? node.get("pointCode").asText() : null;
            String metricCode = node.hasNonNull("metricCode") ? node.get("metricCode").asText() : null;
            if (!node.hasNonNull("value")) {
                throw new BusinessException("JSON 报文缺少 value");
            }
            BigDecimal value = new BigDecimal(node.get("value").asText());
            return new TcpMessage("DATA", deviceCode, pointCode, metricCode, value, text);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("JSON 报文解析失败：" + ex.getMessage());
        }
    }

    private BigDecimal parseValue(String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException("监测值不是合法数字：" + value);
        }
    }
}