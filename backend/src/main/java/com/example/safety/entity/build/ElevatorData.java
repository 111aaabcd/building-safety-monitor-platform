package com.example.safety.entity.build;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * 升降机实时数据（任务 4-1/4-3）。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("elevator_data")
public class ElevatorData implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer assetId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date monitorTime;

    /** 前门锁状态：0 关闭，1 开启 */
    private String beforeLock;
    /** 后门锁状态：0 关闭，1 开启 */
    private String afterLock;
    private Double xAngle;
    private Double yAngle;

    @TableField(exist = false)
    private Double bias;

    private Double height;
    private Double speed;
    private Double weight;
    private Double weightPercent;
    private Double startHeight;
    private Double endHeight;
    private Double avgSpeed;
    /** 起升方向：1-静止，2-上，3-下 */
    private String liftingDirection;
    /** 是否违章：0-正常，1-身份未认证，2-重量违章 */
    private String warningState;
    private Integer numberOfPeople;
    private Double wind;

    /** 显式指定 JSON 字段名，避免 Jackson 把 getXAngle 推导为 xangle。 */
    @JsonProperty("xAngle")
    public Double getXAngle() {
        return xAngle;
    }

    @JsonProperty("xAngle")
    @JsonAlias({"xangle"})
    public ElevatorData setXAngle(Double xAngle) {
        this.xAngle = xAngle;
        return this;
    }

    @JsonProperty("yAngle")
    public Double getYAngle() {
        return yAngle;
    }

    @JsonProperty("yAngle")
    @JsonAlias({"yangle"})
    public ElevatorData setYAngle(Double yAngle) {
        this.yAngle = yAngle;
        return this;
    }

    /** 实时倾斜度 = sqrt(x² + y²)，保留两位小数 */
    public Double getBias() {
        double x = xAngle == null ? 0.0 : xAngle;
        double y = yAngle == null ? 0.0 : yAngle;
        return Math.round(Math.sqrt(x * x + y * y) * 100.0) / 100.0;
    }
}