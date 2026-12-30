package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import org.apache.ibatis.annotations.Mapper;

/** 任务 5-1 环境监测点 Mapper。监测点由系统固定初始化，不提供新增/删除。 */
@Mapper
public interface EnvironmentMonitorPointMapper extends BaseMapper<EnvironmentMonitorPoint> {
}