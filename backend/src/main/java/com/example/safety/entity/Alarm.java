package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("alarm")
public class Alarm {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String alarmNo;
    private Long deviceId;
    private String deviceCode;
    private Long pointId;
    private String pointCode;
    private String metricCode;
    private String metricName;
    private String alarmLevel;
    private BigDecimal alarmValue;
    private String thresholdDesc;
    private String alarmTitle;
    private String alarmContent;
    private LocalDateTime alarmTime;
    private String status;
    private Integer mergeCount;
    private LocalDateTime firstAlarmTime;
    private LocalDateTime lastAlarmTime;
    private String handler;
    private LocalDateTime handleTime;
    private String handleRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String deviceName;
    @TableField(exist = false)
    private String locationName;
}