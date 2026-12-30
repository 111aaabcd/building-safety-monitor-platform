package com.example.safety.entity.environment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 任务 5-1 环境监测点设置。
 * 监测项固定（温度、湿度、风速、噪声、TSP、PM10、PM2.5），只允许更新阈值与基础信息，不提供新增/删除。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("environment_monitor_point")
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnvironmentMonitorPoint implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private String pointCode;

    private String pointName;

    private String deviceCode;

    private String unit;

    private BigDecimal alarmUpper;

    private BigDecimal alarmLower;

    private BigDecimal warnUpper;

    private BigDecimal warnLower;

    /** 任务 5-4：是否关联喷淋联动（0/1，1 表示监测值达到 startSprayValue 时开启同区域喷淋设备） */
    private String isSpraySystem;

    /** 任务 5-4：开启喷淋的监测值上限（监测值大于该值时开启喷淋） */
    private Double startSprayValue;

    /** 任务 5-4：关闭喷淋的监测值下限（监测值小于该值时关闭喷淋） */
    private Double closeSprayValue;

    @TableField(fill = com.baomidou.mybatisplus.annotation.FieldFill.UPDATE)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    private Long updateUserId;

    @TableField(exist = false)
    private String updateUserName;
}