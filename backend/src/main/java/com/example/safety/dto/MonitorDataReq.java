package com.example.safety.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class MonitorDataReq {
    @NotBlank(message = "设备编码不能为空")
    private String deviceCode;
    private Long pointId;
    private String pointCode;
    private String metricCode;
    @NotNull(message = "监测值不能为空")
    private BigDecimal value;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime collectTime;
    private String rawMessage;
}