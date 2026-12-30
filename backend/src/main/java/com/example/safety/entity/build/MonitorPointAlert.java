package com.example.safety.entity.build;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * 危大设备报警/预警记录（任务 4-1/4-2/4-3/4-4）。
 * alertType：0-预警，1-报警；monitorAlertType：2-塔吊，3-升降机，1-通用监测点。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("monitor_point_alert")
public class MonitorPointAlert implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer equipmentId;
    /** 任务 5-2：环境监测点 ID（environment_monitor_point.id），其他报警来源可为空 */
    private Integer monitorPointId;
    /** 0-预警，1-报警 */
    private String alertType;
    private String content;
    /** 2-塔吊，3-升降机，1-通用监测点 */
    private String monitorAlertType;
    private String monitorData;
    private String monitorLog;
    private String recoveryData;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date recoveryTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}