package com.example.safety.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonitorPointReq {
    @NotBlank(message = "监测点编码不能为空")
    private String pointCode;
    @NotBlank(message = "监测点名称不能为空")
    private String pointName;
    @NotNull(message = "所属设备不能为空")
    private Long deviceId;
    @NotBlank(message = "指标编码不能为空")
    private String metricCode;
    @NotBlank(message = "指标名称不能为空")
    private String metricName;
    private String unit;
    private BigDecimal thresholdMin;
    private BigDecimal thresholdMax;
    private String alarmLevel = "MEDIUM";
    private Integer enabled = 1;
    private String remark;
}