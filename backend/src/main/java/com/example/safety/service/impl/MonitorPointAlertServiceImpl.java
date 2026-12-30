package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BuildAlertUtils;
import com.example.safety.common.PageUtil;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.param.MonitorPointAlertParam;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.service.MonitorPointAlertService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitorPointAlertServiceImpl extends ServiceImpl<MonitorPointAlertMapper, MonitorPointAlert>
        implements MonitorPointAlertService {
    @Override
    public BPage<MonitorPointAlert> selectPage(MonitorPointAlertParam bo) {
        MonitorPointAlertParam param = bo == null ? new MonitorPointAlertParam() : bo;
        LambdaQueryWrapper<MonitorPointAlert> wrapper = new LambdaQueryWrapper<>();
        Integer equipmentId = param.getEquipmentId() != null ? param.getEquipmentId() : param.getAssetId();
        if (equipmentId != null) {
            wrapper.eq(MonitorPointAlert::getEquipmentId, equipmentId);
        }
        if (param.getAlertType() != null && !param.getAlertType().isBlank()) {
            wrapper.eq(MonitorPointAlert::getAlertType, param.getAlertType().trim());
        }
        if (param.getMonitorAlertType() != null && !param.getMonitorAlertType().isBlank()) {
            wrapper.eq(MonitorPointAlert::getMonitorAlertType, param.getMonitorAlertType().trim());
        }
        if (param.getContent() != null && !param.getContent().isBlank()) {
            wrapper.like(MonitorPointAlert::getContent, param.getContent().trim());
        }
        if (param.getStartTime() != null) {
            wrapper.ge(MonitorPointAlert::getCreateTime, param.getStartTime());
        }
        if (param.getEndTime() != null) {
            wrapper.le(MonitorPointAlert::getCreateTime, param.getEndTime());
        }
        wrapper.orderByDesc(MonitorPointAlert::getCreateTime).orderByDesc(MonitorPointAlert::getId);
        Page<MonitorPointAlert> result = page(new Page<>(param.resolvePageNum(), param.resolvePageSize()), wrapper);
        return PageUtil.toBPage(result);
    }

    @Override
    public Map<String, Object> weekAlertCount(Integer assetId) {
        List<Map<String, Object>> warnCountList = BuildAlertUtils.normalizeDaily(
                getBaseMapper().getAlarmCountByEquipmentAndDays(assetId, 7, "0"));
        List<Map<String, Object>> alarmCountList = BuildAlertUtils.normalizeDaily(
                getBaseMapper().getAlarmCountByEquipmentAndDays(assetId, 7, "1"));
        List<MonitorPointAlert> all = list(new LambdaQueryWrapper<MonitorPointAlert>()
                .eq(MonitorPointAlert::getEquipmentId, assetId));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("warnCountList", warnCountList);
        map.put("alarmCountList", alarmCountList);
        map.put("alarmTypeList", BuildAlertUtils.groupByContent(all));
        return map;
    }
}