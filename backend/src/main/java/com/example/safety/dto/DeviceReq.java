package com.example.safety.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeviceReq {
    @NotBlank(message = "设备编码不能为空")
    private String deviceCode;
    @NotBlank(message = "设备名称不能为空")
    private String deviceName;
    @NotNull(message = "所属区域不能为空")
    private Long locationId;
    @NotNull(message = "设备类型不能为空")
    private Long typeId;
    private String model;
    private String ipAddress;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime installTime;
    private String remark;

    /** 任务 4：塔吊/升降机专项基础参数，如 ratedMoment、ratedWeight、ascendingSpeed 等 */
    private java.util.Map<String, String> extraParams;
}