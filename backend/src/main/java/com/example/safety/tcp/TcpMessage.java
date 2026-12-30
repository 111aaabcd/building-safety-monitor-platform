package com.example.safety.tcp;

import java.math.BigDecimal;

public record TcpMessage(String type, String deviceCode, String pointCode, String metricCode,
                         BigDecimal value, String rawMessage) {
}