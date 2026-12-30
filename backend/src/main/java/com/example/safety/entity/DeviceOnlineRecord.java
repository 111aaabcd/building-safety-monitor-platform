package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_online_record")
public class DeviceOnlineRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private String deviceCode;
    private String eventType;
    private LocalDateTime eventTime;
    private String source;
    private String message;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String deviceName;
}