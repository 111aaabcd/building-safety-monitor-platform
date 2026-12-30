package com.example.safety.entity.build;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 高支模/深基坑监测点最新值视图对象（任务 4-4）。
 */
@Data
public class MonitorValue implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long monitorPointId;
    private Long equipmentId;
    private String monitorData;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime monitorTime;

    private String monitorPointName;
    private String location;
    private String unit;
    private String equipmentName;
}