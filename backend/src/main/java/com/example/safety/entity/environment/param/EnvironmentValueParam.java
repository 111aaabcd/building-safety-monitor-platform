package com.example.safety.entity.environment.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 任务 5-1 环境监测值分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class EnvironmentValueParam extends PageEntity {
    private String dateType;

    private String monitorPointCode;

    @JsonAlias({"pointName"})
    private String monitorPointName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public <T> BPage<T> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}