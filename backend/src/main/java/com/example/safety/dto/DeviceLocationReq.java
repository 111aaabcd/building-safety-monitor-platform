package com.example.safety.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviceLocationReq {
    @NotBlank(message = "区域名称不能为空")
    private String name;
    private Long parentId = 0L;
    private String locationCode;
    private String address;
    private Integer sortNo = 0;
    private Integer status = 1;
}