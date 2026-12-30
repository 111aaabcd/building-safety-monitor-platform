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
 * 任务 5-1 环境监测值。
 * dateType：real_time 实时数据（仅有 value）；hour_time 每小时统计、day_time 每日统计（含 max/min/avg）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("environment_value")
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnvironmentValue implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String monitorPointCode;

    private Integer assetId;

    @TableField(exist = false)
    private String assetName;

    @TableField(exist = false)
    private String pointName;

    @TableField(exist = false)
    private String unit;

    private Double value;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date monitorTime;

    private String dateType;

    private Double maxValue;

    private Double minValue;

    private Double avgValue;

    @TableField(exist = false)
    private BigDecimal alarmUpper;

    @TableField(exist = false)
    private BigDecimal alarmLower;
}