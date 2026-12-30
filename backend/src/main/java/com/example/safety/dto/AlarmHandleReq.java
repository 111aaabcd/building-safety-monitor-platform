package com.example.safety.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlarmHandleReq {
    @NotBlank(message = "处理类型不能为空")
    private String handleType;
    private String handleRemark;
}