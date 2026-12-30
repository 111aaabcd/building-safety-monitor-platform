package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.entity.build.MonitorValue;
import com.example.safety.mapper.MonitorPointValueMapper;
import com.example.safety.service.MonitorPointValueService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitorPointValueServiceImpl extends ServiceImpl<MonitorPointValueMapper, MonitorValue>
        implements MonitorPointValueService {
    @Override
    public Map<String, List<MonitorValue>> selectMonitor(Integer id) {
        List<MonitorValue> list = getBaseMapper().getMonitorPointByAssetId(id);
        Map<String, List<MonitorValue>> groupedMap = new LinkedHashMap<>();
        if (list == null) {
            return groupedMap;
        }
        for (MonitorValue value : list) {
            String typeKey = value.getMonitorPointName() == null ? "未命名监测点" : value.getMonitorPointName();
            groupedMap.computeIfAbsent(typeKey, k -> new ArrayList<>()).add(value);
        }
        return groupedMap;
    }
}