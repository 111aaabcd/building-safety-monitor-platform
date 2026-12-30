package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("monitor_data")
public class MonitorData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private String deviceCode;
    private Long pointId;
    private String pointCode;
    private String metricCode;
    private BigDecimal metricValue;
    private String unit;
    private LocalDateTime collectTime;
    private Integer alarmFlag;
    private Long alarmId;
    private String rawMessage;
    private LocalDateTime createTime;
}