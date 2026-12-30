package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("camera")
public class Camera {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String cameraCode;
    private String cameraName;
    private Long locationId;
    private Long deviceId;
    private String streamUrl;
    private String snapshotUrl;
    private String protocol;
    private String status;
    private Integer aiEnabled;
    private LocalDateTime lastFrameTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String locationName;
}