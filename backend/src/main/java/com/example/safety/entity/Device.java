package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName("device")
public class Device {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceCode;
    private String deviceName;
    private Long locationId;
    private Long typeId;
    private String model;
    private String ipAddress;
    private String status;
    private LocalDateTime installTime;
    private LocalDateTime lastOnlineTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String locationName;
    @TableField(exist = false)
    private String typeName;
    /** 任务 4：塔吊/升降机专项基础参数（对应 equipment_assets.extraParams） */
    @TableField(exist = false)
    private Map<String, String> extraParams;

    // 任务书兼容字段：device 同时充当设备资产（equipment_assets），便于任务 4 接口沿用 assetId/assetCode/assetName
    public Long getAssetId() {
        return id;
    }

    public String getAssetCode() {
        return deviceCode;
    }

    public String getAssetName() {
        return deviceName;
    }
}