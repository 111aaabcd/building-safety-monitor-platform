package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BuildAlertUtils;
import com.example.safety.common.BuildParamUtils;
import com.example.safety.common.PageUtil;
import com.example.safety.entity.build.ElevatorData;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.param.ElevatorInfoParam;
import com.example.safety.mapper.ElevatorDataMapper;
import com.example.safety.mapper.ElevatorInfoMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.service.ElevatorDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ElevatorDataServiceImpl extends ServiceImpl<ElevatorDataMapper, ElevatorData> implements ElevatorDataService {
    private final ElevatorInfoMapper elevatorInfoMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;

    @Override
    public List<ElevatorData> getData(Integer id) {
        return list(new QueryWrapper<ElevatorData>()
                .eq("asset_id", id)
                .orderByDesc("monitor_time")
                .orderByDesc("id")
                .last("LIMIT 10"));
    }

    @Override
    public Map<String, Object> getAlarmInfo(Integer id) {
        ElevatorInfo elevatorInfo = elevatorInfoMapper.getElevatorByAssetId(id);
        if (elevatorInfo == null) {
            return null;
        }
        Date todayStart = BuildAlertUtils.todayStart();
        List<MonitorPointAlert> todayAlerts = monitorPointAlertMapper.selectList(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", id)
                .ge("create_time", todayStart));
        int todayAlarm = 0;
        int todayWarning = 0;
        for (MonitorPointAlert alert : todayAlerts) {
            if ("1".equals(alert.getAlertType())) {
                todayAlarm++;
            } else if ("0".equals(alert.getAlertType())) {
                todayWarning++;
            }
        }
        List<MonitorPointAlert> totalAlerts = monitorPointAlertMapper.selectList(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", id));
        int totalWarning = 0;
        int totalAlarm = 0;
        for (MonitorPointAlert alert : totalAlerts) {
            if ("1".equals(alert.getAlertType())) {
                totalAlarm++;
            } else if ("0".equals(alert.getAlertType())) {
                totalWarning++;
            }
        }
        List<Map<String, Object>> days30 = BuildAlertUtils.normalizeDaily(
                monitorPointAlertMapper.getAlarmCountByEquipmentAndDays(id, 30, null));

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("todayAlarm", todayAlarm);
        map.put("todayWarning", todayWarning);
        map.put("totalWarning", totalWarning);
        map.put("totalAlarm", totalAlarm);
        map.put("days30", days30);
        map.put("typeList", BuildAlertUtils.groupByContent(totalAlerts));
        return map;
    }

    @Override
    public BPage<ElevatorData> pageHistory(ElevatorInfoParam param) {
        ElevatorInfoParam p = param == null ? new ElevatorInfoParam() : param;
        LambdaQueryWrapper<ElevatorData> wrapper = new LambdaQueryWrapper<>();
        Integer assetId = BuildParamUtils.parseAssetId(p.getAssetId());
        if (assetId != null) {
            wrapper.eq(ElevatorData::getAssetId, assetId);
        }
        if (p.getStartTime() != null) {
            wrapper.ge(ElevatorData::getMonitorTime, p.getStartTime());
        }
        if (p.getEndTime() != null) {
            wrapper.le(ElevatorData::getMonitorTime, p.getEndTime());
        }
        wrapper.orderByDesc(ElevatorData::getMonitorTime).orderByDesc(ElevatorData::getId);
        Page<ElevatorData> result = page(new Page<>(p.resolvePageNum(), p.resolvePageSize()), wrapper);
        return PageUtil.toBPage(result);
    }
}