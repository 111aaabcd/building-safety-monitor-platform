package com.example.safety.entity.camera.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.example.safety.entity.camera.Camera;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 摄像头列表查询参数。
 * 任务书字段：assetName（设备名称模糊）、locationTypeId（位置筛选）、assetCode（设备编号模糊）；
 * 另补充 status、isEnable、locationId 以支持状态与启用状态筛选。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class CameraParam extends PageEntity {
    /** 设备名称（模糊查询） */
    private String assetName;
    /** 位置 ID（任务书沿用字段名 locationTypeId） */
    private Integer locationTypeId;
    /** 位置 ID 别名，便于按 locationId 传参 */
    private Long locationId;
    /** 设备编号（模糊查询） */
    private String assetCode;
    /** 在线状态：1-在线，0-离线 */
    private String status;
    /** 启用状态：1-启用，0-禁用 */
    private String isEnable;
    /** AI 监测类型（按包含匹配） */
    private String aiMonitorType;

    public BPage<Camera> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}