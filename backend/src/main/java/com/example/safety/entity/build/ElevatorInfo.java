package com.example.safety.entity.build;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 升降机基础信息（任务 4-1），assetId 关联设备表 device.id。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("elevator_info")
public class ElevatorInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer assetId;

    @TableField(exist = false)
    private String assetName;

    @TableField(exist = false)
    private String locationName;

    @TableField(exist = false)
    private String assetCode;

    @TableField(exist = false)
    private String platformEqCode;

    private Double ratedWeight;
    private Double basicHeight;
    private Double ascendingSpeed;
    /** 额定载重人数 */
    private Integer ratedLoad;
    private Double cabinSize;
    private Double maxAscendingHeight;
}