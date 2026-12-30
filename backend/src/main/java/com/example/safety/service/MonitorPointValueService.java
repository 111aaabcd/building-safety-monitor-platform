package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.entity.build.MonitorValue;

import java.util.List;
import java.util.Map;

public interface MonitorPointValueService extends IService<MonitorValue> {
    Map<String, List<MonitorValue>> selectMonitor(Integer id);
}