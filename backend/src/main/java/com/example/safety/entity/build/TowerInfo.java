package com.example.safety.entity.build;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 塔吊基础信息（任务 4-1），assetId 关联设备表 device.id。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tower_info")
public class TowerInfo {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer assetId;

    @TableField(exist = false)
    private String assetName;

    @TableField(exist = false)
    private String platformEqCode;

    @TableField(exist = false)
    private String locationName;

    @TableField(exist = false)
    private String assetCode;

    private Double forwardArmLength;
    private Double backwardArmLength;
    private Double maxHeight;
    private Double ratedLoad;
    private Double maxLoad;
    private Double ratedMoment;
}