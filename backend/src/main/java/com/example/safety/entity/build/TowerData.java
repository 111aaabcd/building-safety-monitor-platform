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
 * 塔吊实时数据（任务 4-1/4-2）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("tower_data")
public class TowerData implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer assetId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date monitorTime;

    /** 吊重（t） */
    private Float weight;
    /** 幅度（m） */
    private Float amplitude;
    /** 倾角（°） */
    private Float obliguity;
    /** 风速（m/s） */
    private Float windSpeed;
    /** 力矩（t·m） */
    private Float moment;
    /** 吊钩高度（m） */
    private Float height;
    /** 回转角度（°） */
    private Float rotation;
}