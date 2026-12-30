package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.entity.environment.param.EnvironmentValueParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务 5-1 环境监测值 Mapper。 */
@Mapper
public interface EnvironmentValueMapper extends BaseMapper<EnvironmentValue> {
    /** 每个监测点最新一条 real_time 实时数据（带监测点名称/单位/阈值与设备名称）。 */
    List<EnvironmentValue> getRealTimeList();

    /** 按日期类型、监测点编码/名称、时间范围分页查询（带监测点与设备信息）。 */
    BPage<EnvironmentValue> selectByPage(BPage<EnvironmentValue> page, @Param("data") EnvironmentValueParam param);
}