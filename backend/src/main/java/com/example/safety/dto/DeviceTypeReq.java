package com.example.safety.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviceTypeReq {
    @NotBlank(message = "设备类型名称不能为空")
    private String name;
    private Long parentId = 0L;
    private String typeCode;
    private String icon;
    private String description;
    private Integer sortNo = 0;
    private Integer status = 1;
}