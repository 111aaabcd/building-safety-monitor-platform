package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.build.ElevatorData;
import com.example.safety.entity.build.param.ElevatorInfoParam;

import java.util.List;
import java.util.Map;

public interface ElevatorDataService extends IService<ElevatorData> {
    List<ElevatorData> getData(Integer id);

    Map<String, Object> getAlarmInfo(Integer id);

    BPage<ElevatorData> pageHistory(ElevatorInfoParam param);
}