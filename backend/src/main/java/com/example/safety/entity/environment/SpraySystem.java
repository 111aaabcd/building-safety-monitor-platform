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
import java.util.Date;

/**
 * 任务 5-3 自动喷淋系统执行记录（对应 spray_system）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("spray_system")
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpraySystem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer monitorPointId;

    private Integer locationId;

    private Integer equipmentId;

    private String triggerType;

    private String operationType;

    private String operationReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;

    @TableField(exist = false)
    private String pointName;

    @TableField(exist = false)
    private String assetName;

    @TableField(exist = false)
    private String assetLocation;
}