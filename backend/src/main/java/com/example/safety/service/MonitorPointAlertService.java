package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.param.MonitorPointAlertParam;

import java.util.Map;

public interface MonitorPointAlertService extends IService<MonitorPointAlert> {
    BPage<MonitorPointAlert> selectPage(MonitorPointAlertParam monitorPointAlert);

    Map<String, Object> weekAlertCount(Integer assetId);
}