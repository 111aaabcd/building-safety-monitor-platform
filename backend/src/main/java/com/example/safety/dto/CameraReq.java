package com.example.safety.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CameraReq {
    @NotBlank(message = "摄像头编码不能为空")
    private String cameraCode;
    @NotBlank(message = "摄像头名称不能为空")
    private String cameraName;
    private Long locationId;
    private Long deviceId;
    private String streamUrl;
    private String snapshotUrl;
    private String protocol = "RTSP";
    private String status = "OFFLINE";
    private Integer aiEnabled = 1;
    private String remark;
}