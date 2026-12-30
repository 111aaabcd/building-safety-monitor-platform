package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BuildAlertUtils;
import com.example.safety.common.BuildParamUtils;
import com.example.safety.common.PageUtil;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.TowerData;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.entity.build.param.TowerInfoParam;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.mapper.TowerDataMapper;
import com.example.safety.mapper.TowerInfoMapper;
import com.example.safety.mapper.TowerWorkInfoMapper;
import com.example.safety.service.TowerDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TowerDataServiceImpl extends ServiceImpl<TowerDataMapper, TowerData> implements TowerDataService {
    private final TowerWorkInfoMapper towerWorkInfoMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;
    private final TowerInfoMapper towerInfoMapper;

    @Override
    public Map<String, Object> getWorkInfo(Integer id) {
        TowerInfo towerInfo = towerInfoMapper.getTowerByAssetId(id);
        if (towerInfo == null) {
            return null;
        }
        Date todayStart = BuildAlertUtils.todayStart();
        List<TowerWorkInfo> works = towerWorkInfoMapper.selectList(new QueryWrapper<TowerWorkInfo>()
                .eq("asset_id", id)
                .ge("start_time", todayStart));
        List<MonitorPointAlert> alerts = monitorPointAlertMapper.selectList(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", id)
                .ge("create_time", todayStart));

        double totalWorkTime = 0;
        double totalLoad = 0;
        double totalEffect = 0;
        for (TowerWorkInfo work : works) {
            if (work.getStartTime() != null && work.getEndTime() != null) {
                long minutes = Duration.between(work.getStartTime().toInstant(), work.getEndTime().toInstant()).toMinutes();
                totalWorkTime += Math.max(minutes, 0);
            }
            totalLoad += work.getWeight() == null ? 0 : work.getWeight();
            totalEffect += calculateEfficiency(work);
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalWorkTime", totalWorkTime);
        map.put("totalLoad", round2(totalLoad));
        map.put("totalTimes", works.size());
        map.put("totalEffect", round2(totalEffect));
        map.put("totalAlarm", alerts.size());
        return map;
    }

    @Override
    public Map<String, Object> getAlarmInfo(Integer id) {
        TowerInfo towerInfo = towerInfoMapper.getTowerByAssetId(id);
        if (towerInfo == null) {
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
        List<Map<String, Object>> days30Alarm = BuildAlertUtils.normalizeDaily(
                monitorPointAlertMapper.getAlarmCountByEquipmentAndDays(id, 30, "1"));
        List<Map<String, Object>> days30Warning = BuildAlertUtils.normalizeDaily(
                monitorPointAlertMapper.getAlarmCountByEquipmentAndDays(id, 30, "0"));

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("todayAlarm", todayAlarm);
        map.put("todayWarning", todayWarning);
        map.put("totalWarning", totalWarning);
        map.put("totalAlarm", totalAlarm);
        map.put("days30Alarm", days30Alarm);
        map.put("days30Warning", days30Warning);
        map.put("typeList", BuildAlertUtils.groupByContent(totalAlerts));
        return map;
    }

    @Override
    public List<TowerData> getData(Integer id) {
        return list(new QueryWrapper<TowerData>()
                .eq("asset_id", id)
                .orderByDesc("monitor_time")
                .orderByDesc("id")
                .last("LIMIT 10"));
    }

    @Override
    public BPage<TowerData> pageHistory(TowerInfoParam param) {
        TowerInfoParam p = param == null ? new TowerInfoParam() : param;
        LambdaQueryWrapper<TowerData> wrapper = new LambdaQueryWrapper<>();
        Integer assetId = BuildParamUtils.parseAssetId(p.getAssetId());
        if (assetId != null) {
            wrapper.eq(TowerData::getAssetId, assetId);
        }
        if (p.getStartTime() != null) {
            wrapper.ge(TowerData::getMonitorTime, p.getStartTime());
        }
        if (p.getEndTime() != null) {
            wrapper.le(TowerData::getMonitorTime, p.getEndTime());
        }
        wrapper.orderByDesc(TowerData::getMonitorTime).orderByDesc(TowerData::getId);
        Page<TowerData> result = page(new Page<>(p.resolvePageNum(), p.resolvePageSize()), wrapper);
        return PageUtil.toBPage(result);
    }

    /**
     * 单次作业功效 = (平均吊重 × 直线移动距离) / 作业循环时间(min) × 难度系数。
     */
    public static double calculateEfficiency(TowerWorkInfo workInfo) {
        if (workInfo == null || workInfo.getStartTime() == null || workInfo.getEndTime() == null) {
            return 0;
        }
        long timeDiff = workInfo.getEndTime().getTime() - workInfo.getStartTime().getTime();
        if (timeDiff <= 0) {
            return 0;
        }
        double cycleTimeMinutes = TimeUnit.MILLISECONDS.toMinutes(timeDiff);
        if (cycleTimeMinutes <= 0) {
            cycleTimeMinutes = 1.0;
        }
        double averageWeight = workInfo.getWeight() == null ? 0 : workInfo.getWeight();
        double difficultyFactor = calculateDifficultyFactor(workInfo);
        double horizontalDistance = Math.abs(nullSafe(workInfo.getLiftingPointRadius())
                - nullSafe(workInfo.getLiftingPointRadiusUnload()));
        double verticalDistance = Math.abs(nullSafe(workInfo.getLiftingPointHeight())
                - nullSafe(workInfo.getLiftingPointHeightUnload()));
        double totalDistance = Math.sqrt(horizontalDistance * horizontalDistance + verticalDistance * verticalDistance);
        return (averageWeight * totalDistance) / cycleTimeMinutes * difficultyFactor;
    }

    /**
     * 难度系数 = 1 × (1 + 最大幅度/50×0.3) × (1 + 最大高度/100×0.2)
     *          × (1 + 最小角度差/180×0.2) × (1 + 风速/10×0.3)。
     */
    private static double calculateDifficultyFactor(TowerWorkInfo workInfo) {
        double factor = 1.0;
        if (workInfo.getMaxRadius() != null) {
            factor *= (1 + workInfo.getMaxRadius() / 50 * 0.3);
        }
        if (workInfo.getMaxHeight() != null) {
            factor *= (1 + workInfo.getMaxHeight() / 100 * 0.2);
        }
        if (workInfo.getStartAngle() != null && workInfo.getEndAngle() != null) {
            double raw = Math.abs(workInfo.getEndAngle() - workInfo.getStartAngle()) % 360;
            double angleDiff = Math.min(raw, 360 - raw);
            factor *= (1 + angleDiff / 180 * 0.2);
        }
        if (workInfo.getMaxWindSpeed() != null) {
            factor *= (1 + Math.abs(workInfo.getMaxWindSpeed()) / 10 * 0.3);
        }
        return factor;
    }

    private static double nullSafe(Number value) {
        return value == null ? 0 : value.doubleValue();
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}