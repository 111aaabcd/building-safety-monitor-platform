package com.example.safety.entity.camera.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.example.safety.entity.camera.AiAlert;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 任务 3-3 监测报警记录查询参数。
 * 支持设备编号/报警类型模糊匹配、报警状态精确匹配、报警时间范围筛选。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class AiAlertParam extends PageEntity {
    private String assetCode;
    private String alertType;
    private String alertStatus;
    private String startTime;
    private String endTime;

    public BPage<AiAlert> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}