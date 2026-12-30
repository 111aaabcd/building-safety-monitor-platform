package com.example.safety.entity.camera;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 任务 3-1 摄像头设备实体，对应表 device_camera。
 * 设备名称、编号、位置等信息来自设备资产视图 equipment_assets / equipment_location。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("device_camera")
public class Camera implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 设备资产 ID（对应设备表 device.id） */
    private Long assetId;

    /** 设备名称（关联查询） */
    @TableField(exist = false)
    private String assetName;

    /** 设备编号（关联查询） */
    @TableField(exist = false)
    private String assetCode;

    /** 状态：1-在线，0-离线 */
    private String status;

    /** 当前设备是否启用：1-启用，0-禁用 */
    private String isEnable;

    /** WVP 视频播放地址 */
    private String wvpOpenUrl;

    /** AI 监测类型（字典项，多个以逗号分隔：1 安全帽,2 安全衣,3 吸烟,6 明火） */
    private String aiMonitorType;

    /** 排序序号 */
    private Integer sort;

    /** 安装位置 ID（关联查询） */
    @TableField(exist = false)
    private Long locationId;

    /** 安装位置名称（关联查询） */
    @TableField(exist = false)
    private String locationName;

    /** 创建时间（取设备资产创建时间） */
    @TableField(exist = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 备注信息 */
    private String remark;
}