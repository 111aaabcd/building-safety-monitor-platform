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
import java.util.Date;

/**
 * 任务 3-3 AI 图片识别报警实体，对应表 ai_alert。
 * 报警状态建议：1-未处置，2-处置中，3-已处置（接口透传字符串，不强制枚举）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("ai_alert")
public class AiAlert implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date alertTime;

    /** 报警类型，多个用逗号分隔（保存检测类型编号，如 1,3） */
    private String alertType;

    /** 报警位置（非数据库字段，可由 locationName 派生） */
    @TableField(exist = false)
    private String alertPosition;

    /** 报警详细描述，多个用逗号分隔 */
    private String alertContent;

    /** 报警重绘图片文件名（位于 ai_image 目录） */
    private String alertImg;

    /** 报警状态：1未处置，2处置中，3已处置 */
    private String alertStatus;

    private String handleBy;
    private String handleContent;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date handleTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    private Long updateUserId;

    /** 触发报警的设备资产 ID（对应 device_camera.asset_id） */
    private Integer equipmentId;

    /** 设备编号（关联查询，非数据库字段） */
    @TableField(exist = false)
    private String code;

    /** 设备名称（关联查询，非数据库字段） */
    @TableField(exist = false)
    private String assetName;

    /** 安装位置名称（关联查询，非数据库字段） */
    @TableField(exist = false)
    private String locationName;

    public void addAlertType(String type) {
        if (alertType == null || alertType.isBlank()) {
            alertType = type;
        } else {
            alertType = alertType + "," + type;
        }
    }

    public void addAlertContent(String content) {
        if (alertContent == null || alertContent.isBlank()) {
            alertContent = content;
        } else {
            alertContent = alertContent + "," + content;
        }
    }
}