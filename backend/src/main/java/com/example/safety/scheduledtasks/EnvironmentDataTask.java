package com.example.safety.scheduledtasks;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.safety.entity.Device;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.EnvironmentMonitorPointMapper;
import com.example.safety.mapper.EnvironmentValueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务 5-2 环境数据周期处理定时任务：
 * - 每小时整点统计上一小时 real_time 数据，生成 hour_time（max/min/avg/value）；
 * - 每天 0 点统计上一天 real_time 数据，生成 day_time（max/min/avg/value）；
 * - 每天统计完成后清理 30 天前的 real_time 数据，hour_time/day_time 永久保留。
 * 统计写入具备幂等性：同一监测点同一统计时间点已存在则更新，不重复插入。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvironmentDataTask {
    private static final String REAL_TIME = "real_time";
    private static final String HOUR_TIME = "hour_time";
    private static final String DAY_TIME = "day_time";

    private final EnvironmentMonitorPointMapper environmentMonitorPointMapper;
    private final EnvironmentValueMapper environmentValueMapper;
    private final DeviceMapper deviceMapper;

    /** 每小时整点执行：统计刚结束的上一个小时。 */
    @Scheduled(cron = "${app.env.hourly-cron:0 0 * * * ?}")
    public void environmentDataTask() {
        LocalDateTime hourTime = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        int count = aggregateHour(hourTime);
        log.info("环境数据小时统计完成：统计时间点 {}，生成/更新 {} 条 hour_time 记录", hourTime, count);
    }

    /** 每天 0 点执行：统计上一天并清理 30 天前的实时数据。 */
    @Scheduled(cron = "${app.env.daily-cron:0 0 0 * * ?}")
    public void environmentDataTask2() {
        LocalDateTime dayStart = LocalDateTime.now().truncatedTo(ChronoUnit.DAYS);
        int[] result = aggregateDayAndClean(dayStart);
        log.info("环境数据日统计完成：统计时间点 {}，生成/更新 {} 条 day_time 记录，清理 {} 条 30 天前实时数据",
                dayStart, result[0], result[1]);
    }

    /** 统计 [hourTime - 1h, hourTime) 的实时数据，统计结果 monitorTime 记为 hourTime（整点边界）。 */
    public int aggregateHour(LocalDateTime hourTime) {
        LocalDateTime from = hourTime.minusHours(1);
        List<EnvironmentMonitorPoint> points = environmentMonitorPointMapper.selectList(null);
        int count = 0;
        Map<String, Integer> deviceCache = new HashMap<>();
        for (EnvironmentMonitorPoint point : points) {
            List<EnvironmentValue> values = queryRealTime(point.getPointCode(), from, hourTime);
            if (values.isEmpty()) {
                continue;
            }
            DoubleSummaryStatistics stats = values.stream().mapToDouble(EnvironmentValue::getValue).summaryStatistics();
            double avg = stats.getAverage();
            upsertStat(point.getPointCode(), resolveAssetId(point.getDeviceCode(), deviceCache), HOUR_TIME,
                    toDate(hourTime), avg, stats.getMax(), stats.getMin());
            count++;
        }
        return count;
    }

    /** 统计 [dayStart - 1d, dayStart) 的实时数据生成 day_time，并清理 dayStart - 30 天前的 real_time。 */
    public int[] aggregateDayAndClean(LocalDateTime dayStart) {
        LocalDateTime from = dayStart.minusDays(1);
        List<EnvironmentMonitorPoint> points = environmentMonitorPointMapper.selectList(null);
        int count = 0;
        Map<String, Integer> deviceCache = new HashMap<>();
        for (EnvironmentMonitorPoint point : points) {
            List<EnvironmentValue> values = queryRealTime(point.getPointCode(), from, dayStart);
            if (values.isEmpty()) {
                continue;
            }
            DoubleSummaryStatistics stats = values.stream().mapToDouble(EnvironmentValue::getValue).summaryStatistics();
            double avg = stats.getAverage();
            upsertStat(point.getPointCode(), resolveAssetId(point.getDeviceCode(), deviceCache), DAY_TIME,
                    toDate(dayStart), avg, stats.getMax(), stats.getMin());
            count++;
        }
        int cleaned = cleanupRealTimeBefore(toDate(dayStart.minusDays(30)));
        return new int[]{count, cleaned};
    }

    /** 清理实时数据中 monitorTime 早于 cutoff 的记录，返回删除条数（统计数据不清理）。 */
    public int cleanupRealTimeBefore(Date cutoff) {
        return environmentValueMapper.delete(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getDateType, REAL_TIME)
                .lt(EnvironmentValue::getMonitorTime, cutoff));
    }

    private List<EnvironmentValue> queryRealTime(String pointCode, LocalDateTime from, LocalDateTime to) {
        return environmentValueMapper.selectList(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, pointCode)
                .eq(EnvironmentValue::getDateType, REAL_TIME)
                .ge(EnvironmentValue::getMonitorTime, toDate(from))
                .lt(EnvironmentValue::getMonitorTime, toDate(to))
                .isNotNull(EnvironmentValue::getValue));
    }

    private void upsertStat(String pointCode, Integer assetId, String dateType, Date statTime,
                            double avg, double max, double min) {
        EnvironmentValue existing = environmentValueMapper.selectOne(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, pointCode)
                .eq(EnvironmentValue::getDateType, dateType)
                .eq(EnvironmentValue::getMonitorTime, statTime)
                .last("LIMIT 1"));
        if (existing == null) {
            EnvironmentValue stat = new EnvironmentValue()
                    .setMonitorPointCode(pointCode)
                    .setAssetId(assetId)
                    .setValue(avg)
                    .setAvgValue(avg)
                    .setMaxValue(max)
                    .setMinValue(min)
                    .setMonitorTime(statTime)
                    .setDateType(dateType);
            environmentValueMapper.insert(stat);
        } else {
            existing.setAssetId(assetId);
            existing.setValue(avg);
            existing.setAvgValue(avg);
            existing.setMaxValue(max);
            existing.setMinValue(min);
            environmentValueMapper.updateById(existing);
        }
    }

    private Integer resolveAssetId(String deviceCode, Map<String, Integer> cache) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return null;
        }
        return cache.computeIfAbsent(deviceCode, code -> {
            List<Device> devices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                    .eq(Device::getDeviceCode, code).last("LIMIT 1"));
            return devices.isEmpty() || devices.get(0).getId() == null ? null : devices.get(0).getId().intValue();
        });
    }

    private Date toDate(LocalDateTime time) {
        return Date.from(time.atZone(ZoneId.systemDefault()).toInstant());
    }
}