package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.entity.environment.param.EnvironmentValueParam;

import java.util.Map;

/** 任务 5-1 环境监测值服务。 */
public interface EnvironmentValueService extends IService<EnvironmentValue> {
    /** 环境监控大屏综合数据：实时值、24 小时空气质量/噪声、近一周温度与 PM2.5、空气质量分级、最近喷淋记录。 */
    Map<String, Object> getEnvironmentInfo();

    /** 环境监测值分页查询。 */
    BPage<EnvironmentValue> selectByPage(EnvironmentValueParam param);
}