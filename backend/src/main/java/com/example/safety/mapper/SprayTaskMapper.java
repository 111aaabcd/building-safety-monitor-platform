package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.entity.environment.param.SprayTaskParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 任务 5-3 喷淋任务配置 Mapper。 */
@Mapper
public interface SprayTaskMapper extends BaseMapper<SprayTask> {
    /** 喷淋任务配置分页查询：按名称模糊、启用状态筛选并关联位置名称。 */
    BPage<SprayTask> selectTaskByPage(BPage<SprayTask> page, @Param("data") SprayTaskParam param);
}