package com.example.safety.entity.build.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 危大设备报警历史查询参数（任务 4-1 补充接口）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MonitorPointAlertParam extends PageEntity {
    private Integer equipmentId;
    private Integer assetId;
    private String alertType;
    private String monitorAlertType;
    private String content;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public <T> BPage<T> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}