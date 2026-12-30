package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.entity.Device;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.param.EnvironmentValueParam;
import com.example.safety.entity.environment.param.SpraySystemParam;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.EnvironmentMonitorPointMapper;
import com.example.safety.mapper.EnvironmentValueMapper;
import com.example.safety.mapper.SpraySystemMapper;
import com.example.safety.service.EnvironmentValueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务 5-1 环境监测值服务：
 * 实时值 = 每个监测点最新一条 real_time；24 小时趋势 = 过去 24 小时的 hour_time；
 * 近一周温度/PM2.5 = 近 7 个自然日的 day_time；空气质量分级按 PM2.5 日均值统计。
 */
@Service
@RequiredArgsConstructor
public class EnvironmentValueServiceImpl extends ServiceImpl<EnvironmentValueMapper, EnvironmentValue>
        implements EnvironmentValueService {
    private static final String REAL_TIME = "real_time";
    private static final String HOUR_TIME = "hour_time";
    private static final String DAY_TIME = "day_time";

    private final EnvironmentMonitorPointMapper environmentMonitorPointMapper;
    private final DeviceMapper deviceMapper;
    private final SpraySystemMapper spraySystemMapper;

    @Override
    public Map<String, Object> getEnvironmentInfo() {
        Map<String, Object> result = new LinkedHashMap<>();

        // a) 实时温湿度、风速、噪声、TSP、PM10、PM2.5（每个监测点最新 real_time）
        List<EnvironmentValue> realTimeList = baseMapper.getRealTimeList();

        Date now = new Date();
        Date oneDayAgo = new Date(now.getTime() - 24L * 60 * 60 * 1000);

        // b) 24 小时内的空气质量（PM10、PM2.5）和噪声（hour_time）
        List<EnvironmentValue> pm25List = querySeries("pm25", HOUR_TIME, oneDayAgo);
        List<EnvironmentValue> pm10List = querySeries("pm10", HOUR_TIME, oneDayAgo);
        List<EnvironmentValue> noiseList = querySeries("noise", HOUR_TIME, oneDayAgo);

        // c) 近一周温度（day_time，含每日最高/最低/平均）
        Date oneWeekAgo = Date.from(LocalDate.now().minusDays(6).atStartOfDay(ZoneId.systemDefault()).toInstant());
        List<EnvironmentValue> temperatureList = querySeries("temp", DAY_TIME, oneWeekAgo);

        // d) 近一周 PM2.5 日均值（day_time）
        List<EnvironmentValue> pm25AvgList = querySeries("pm25", DAY_TIME, oneWeekAgo);

        Map<String, EnvironmentMonitorPoint> points = loadPoints();
        Map<Integer, String> deviceNames = loadDeviceNames();
        enrich(realTimeList, points, deviceNames);
        enrich(pm25List, points, deviceNames);
        enrich(pm10List, points, deviceNames);
        enrich(noiseList, points, deviceNames);
        enrich(temperatureList, points, deviceNames);
        enrich(pm25AvgList, points, deviceNames);

        // e) 历史空气质量分析：按 PM2.5 统计周期内平均值分级
        List<Map<String, Object>> airQuality = buildAirQuality(pm25AvgList);

        // f) 最近 7 条喷淋启停记录（任务 5-3 补充）
        SpraySystemParam sprayParam = new SpraySystemParam();
        sprayParam.setPageNum(1);
        sprayParam.setPageSize(7);
        BPage<SpraySystem> sprayPage = spraySystemMapper.selectByPage(sprayParam.parse(), sprayParam);

        result.put("realTimeList", realTimeList);
        result.put("pm25List", pm25List);
        result.put("pm10List", pm10List);
        result.put("noiseList", noiseList);
        result.put("temperatureList", temperatureList);
        result.put("pm25AvgList", pm25AvgList);
        result.put("airQuality", airQuality);
        result.put("spraySystem", sprayPage == null ? new ArrayList<>() : sprayPage.getRecords());
        return result;
    }

    @Override
    public BPage<EnvironmentValue> selectByPage(EnvironmentValueParam param) {
        EnvironmentValueParam query = param == null ? new EnvironmentValueParam() : param;
        if (query.getMonitorPointName() != null && !query.getMonitorPointName().isBlank()) {
            query.setMonitorPointName(query.getMonitorPointName().trim());
        }
        if (query.getMonitorPointCode() != null && !query.getMonitorPointCode().isBlank()) {
            query.setMonitorPointCode(query.getMonitorPointCode().trim());
        }
        if (query.getDateType() != null && !query.getDateType().isBlank()) {
            query.setDateType(query.getDateType().trim());
        }
        return baseMapper.selectByPage(query.parse(), query);
    }

    private List<EnvironmentValue> querySeries(String pointCode, String dateType, Date from) {
        List<EnvironmentValue> list = baseMapper.selectList(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, pointCode)
                .eq(EnvironmentValue::getDateType, dateType)
                .ge(EnvironmentValue::getMonitorTime, from)
                .le(EnvironmentValue::getMonitorTime, new Date())
                .orderByAsc(EnvironmentValue::getMonitorTime)
                .orderByAsc(EnvironmentValue::getId));
        return list == null ? new ArrayList<>() : list;
    }

    private Map<String, EnvironmentMonitorPoint> loadPoints() {
        Map<String, EnvironmentMonitorPoint> map = new HashMap<>();
        for (EnvironmentMonitorPoint point : environmentMonitorPointMapper.selectList(null)) {
            map.put(point.getPointCode(), point);
        }
        return map;
    }

    private Map<Integer, String> loadDeviceNames() {
        Map<Integer, String> map = new HashMap<>();
        for (Device device : deviceMapper.selectList(null)) {
            if (device.getId() != null) {
                map.put(device.getId().intValue(), device.getDeviceName());
            }
        }
        return map;
    }

    private void enrich(List<EnvironmentValue> values, Map<String, EnvironmentMonitorPoint> points,
                        Map<Integer, String> deviceNames) {
        if (values == null) {
            return;
        }
        for (EnvironmentValue value : values) {
            EnvironmentMonitorPoint point = points.get(value.getMonitorPointCode());
            if (point != null) {
                value.setPointName(point.getPointName());
                value.setUnit(point.getUnit());
                value.setAlarmUpper(point.getAlarmUpper());
                value.setAlarmLower(point.getAlarmLower());
            }
            if (value.getAssetId() != null) {
                value.setAssetName(deviceNames.get(value.getAssetId()));
            }
        }
    }

    /** 0<优<=35<良<=75<轻度污染<=115<中度污染<=150<重度污染<=250<严重污染；非正数/空值归为数据异常。 */
    public static List<Map<String, Object>> buildAirQuality(List<EnvironmentValue> pm25DayValues) {
        String[] order = {"优", "良", "轻度污染", "中度污染", "重度污染", "严重污染", "数据异常"};
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (pm25DayValues != null) {
            for (EnvironmentValue item : pm25DayValues) {
                Double v = item == null ? null : (item.getAvgValue() != null ? item.getAvgValue() : item.getValue());
                counts.merge(levelOf(v), 1, Integer::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (String level : order) {
            Integer count = counts.get(level);
            if (count != null && count > 0) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("level", level);
                row.put("count", count);
                result.add(row);
            }
        }
        return result;
    }

    public static String levelOf(Double value) {
        if (value == null || value <= 0) {
            return "数据异常";
        }
        if (value <= 35) {
            return "优";
        }
        if (value <= 75) {
            return "良";
        }
        if (value <= 115) {
            return "轻度污染";
        }
        if (value <= 150) {
            return "中度污染";
        }
        if (value <= 250) {
            return "重度污染";
        }
        return "严重污染";
    }
}