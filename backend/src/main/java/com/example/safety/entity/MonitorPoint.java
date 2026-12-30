package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("monitor_point")
public class MonitorPoint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String pointCode;
    private String pointName;
    private Long deviceId;
    private String metricCode;
    private String metricName;
    private String unit;
    private BigDecimal thresholdMin;
    private BigDecimal thresholdMax;
    private String alarmLevel;
    private Integer enabled;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String deviceCode;
    @TableField(exist = false)
    private String deviceName;
}