package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.build.TowerData;
import com.example.safety.entity.build.param.TowerInfoParam;

import java.util.List;
import java.util.Map;

public interface TowerDataService extends IService<TowerData> {
    Map<String, Object> getWorkInfo(Integer id);

    Map<String, Object> getAlarmInfo(Integer id);

    List<TowerData> getData(Integer id);

    BPage<TowerData> pageHistory(TowerInfoParam param);
}