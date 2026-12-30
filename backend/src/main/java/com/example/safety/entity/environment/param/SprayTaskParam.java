package com.example.safety.entity.environment.param;

import com.example.safety.common.BPage;
import com.example.safety.common.PageEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 任务 5-3 喷淋任务配置分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SprayTaskParam extends PageEntity {
    private String taskName;

    private String isEnable;

    public <T> BPage<T> parse() {
        return new BPage<>(resolvePageNum(), resolvePageSize());
    }
}