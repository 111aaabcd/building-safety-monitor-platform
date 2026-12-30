package com.example.safety.entity.build.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

@Data
@EqualsAndHashCode(callSuper = false)
public class ElevatorInfoParam extends PageEntity {
    /** 设备ID（assetId），兼容数字或字符串传参 */
    private String assetId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public <T> BPage<T> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}