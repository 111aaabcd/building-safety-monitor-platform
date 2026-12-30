package com.example.safety.entity.environment.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 任务 5-3 喷淋记录分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SpraySystemParam extends PageEntity {
    private String assetName;

    private String locationName;

    private String operationType;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public <T> BPage<T> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}