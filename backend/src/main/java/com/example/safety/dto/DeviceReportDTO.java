package com.example.safety.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

/**
 * 任务 4-2/4-3 设备上报报文：id + 设备对接码 code + properties。
 * 实时数据以 properties 是否包含 monitorTime 判断；作业数据以是否包含 startTime 判断。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DeviceReportDTO {
    private String id;
    private String code;
    private Map<String, Object> properties;
}