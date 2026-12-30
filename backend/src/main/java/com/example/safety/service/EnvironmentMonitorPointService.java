package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;

import java.util.List;

/** 任务 5-1 环境监测点服务。 */
public interface EnvironmentMonitorPointService extends IService<EnvironmentMonitorPoint> {
    /** 查询全部环境监测点（附带更新人名称）。 */
    List<EnvironmentMonitorPoint> listPoints();

    /** 按监测点 ID 更新阈值/基础信息，监测点不允许新增或删除。 */
    EnvironmentMonitorPoint updatePoint(EnvironmentMonitorPoint point);
}