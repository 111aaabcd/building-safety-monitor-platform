package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.common.PageResult;
import com.example.safety.dto.AlarmHandleReq;
import com.example.safety.entity.*;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.mapper.AlarmHandleRecordMapper;
import com.example.safety.mapper.AlarmMapper;
import com.example.safety.mapper.DeviceLocationMapper;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AlarmService extends ServiceImpl<AlarmMapper, Alarm> {
    private final AlarmHandleRecordMapper handleRecordMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceLocationMapper locationMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;

    @Value("${app.alarm.merge-window-minutes:5}")
    private long mergeWindowMinutes;

    public PageResult<Alarm> pageAlarms(String status, String level, String keyword, long page, long size) {
        LambdaQueryWrapper<Alarm> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(Alarm::getStatus, status);
        }
        if (level != null && !level.isBlank()) {
            wrapper.eq(Alarm::getAlarmLevel, level);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Alarm::getAlarmNo, keyword.trim())
                    .or().like(Alarm::getDeviceCode, keyword.trim())
                    .or().like(Alarm::getMetricName, keyword.trim())
                    .or().like(Alarm::getAlarmTitle, keyword.trim()));
        }
        wrapper.orderByDesc(Alarm::getLastAlarmTime).orderByDesc(Alarm::getId);
        Page<Alarm> result = page(new Page<>(page, size), wrapper);
        enrich(result.getRecords());
        return PageResult.of(result);
    }

    public Alarm getDetail(Long id) {
        Alarm alarm = getById(id);
        if (alarm == null) {
            throw new BusinessException(404, "报警不存在");
        }
        enrich(List.of(alarm));
        return alarm;
    }

    public List<AlarmHandleRecord> records(Long alarmId) {
        return handleRecordMapper.selectList(new LambdaQueryWrapper<AlarmHandleRecord>()
                .eq(AlarmHandleRecord::getAlarmId, alarmId)
                .orderByDesc(AlarmHandleRecord::getHandleTime));
    }

    @Transactional
    public Alarm createOrMerge(MonitorPoint point, Device device, BigDecimal value, LocalDateTime alarmTime) {
        String thresholdDesc = buildThresholdDesc(point);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusMinutes(mergeWindowMinutes);

        Alarm open = lambdaQuery()
                .eq(Alarm::getStatus, "OPEN")
                .eq(Alarm::getDeviceId, device.getId())
                .eq(Alarm::getPointId, point.getId())
                .eq(Alarm::getMetricCode, point.getMetricCode())
                .ge(Alarm::getLastAlarmTime, windowStart)
                .orderByDesc(Alarm::getId)
                .last("LIMIT 1")
                .one();

        if (open != null) {
            open.setMergeCount((open.getMergeCount() == null ? 1 : open.getMergeCount()) + 1);
            open.setAlarmValue(value);
            open.setAlarmContent("持续超阈值：" + point.getMetricName() + " 当前值 " + value.toPlainString()
                    + (point.getUnit() == null ? "" : point.getUnit()) + "，" + thresholdDesc);
            open.setLastAlarmTime(alarmTime);
            open.setUpdateTime(now);
            updateById(open);
            mirrorToMonitorPointAlert(open, point, value, alarmTime, false);
            return open;
        }

        Alarm alarm = new Alarm();
        alarm.setAlarmNo(generateAlarmNo());
        alarm.setDeviceId(device.getId());
        alarm.setDeviceCode(device.getDeviceCode());
        alarm.setPointId(point.getId());
        alarm.setPointCode(point.getPointCode());
        alarm.setMetricCode(point.getMetricCode());
        alarm.setMetricName(point.getMetricName());
        alarm.setAlarmLevel(point.getAlarmLevel() == null ? "MEDIUM" : point.getAlarmLevel());
        alarm.setAlarmValue(value);
        alarm.setThresholdDesc(thresholdDesc);
        alarm.setAlarmTitle(device.getDeviceName() + " - " + point.getMetricName() + "超阈值");
        alarm.setAlarmContent("监测点[" + point.getPointName() + "]采集值 " + value.toPlainString()
                + (point.getUnit() == null ? "" : point.getUnit()) + "，" + thresholdDesc);
        alarm.setAlarmTime(alarmTime);
        alarm.setStatus("OPEN");
        alarm.setMergeCount(1);
        alarm.setFirstAlarmTime(alarmTime);
        alarm.setLastAlarmTime(alarmTime);
        alarm.setCreateTime(now);
        alarm.setUpdateTime(now);
        save(alarm);
        mirrorToMonitorPointAlert(alarm, point, value, alarmTime, true);
        return alarm;
    }

    /**
     * 任务 4-4：通用监测报警同步写入 monitor_point_alert（monitorAlertType=1），
     * 使高支模/深基坑的 /hfAndDfp/alarm/{id} 统计可以看到通用监测点模拟/采集触发的报警。
     */
    private void mirrorToMonitorPointAlert(Alarm alarm, MonitorPoint point, BigDecimal value,
                                           LocalDateTime alarmTime, boolean created) {
        if (deviceMapper.selectById(alarm.getDeviceId()) == null) {
            return;
        }
        int equipmentId = alarm.getDeviceId().intValue();
        String alertType = ("HIGH".equals(alarm.getAlarmLevel()) || "CRITICAL".equals(alarm.getAlarmLevel())) ? "1" : "0";
        String content = (point.getMetricName() == null ? "监测点" : point.getMetricName()) + "超阈值";
        Date createTime = Date.from(alarmTime.atZone(java.time.ZoneId.systemDefault()).toInstant());
        if (!created) {
            MonitorPointAlert existing = monitorPointAlertMapper.selectOne(
                    new LambdaQueryWrapper<MonitorPointAlert>()
                            .eq(MonitorPointAlert::getEquipmentId, equipmentId)
                            .eq(MonitorPointAlert::getMonitorAlertType, "1")
                            .eq(MonitorPointAlert::getContent, content)
                            .orderByDesc(MonitorPointAlert::getId)
                            .last("LIMIT 1"));
            if (existing != null) {
                existing.setAlertType(alertType);
                existing.setMonitorData(value.toPlainString());
                existing.setMonitorLog(existing.getMonitorLog() == null ? alarm.getAlarmContent()
                        : existing.getMonitorLog() + "\r\n" + alarm.getAlarmContent());
                existing.setUpdateTime(new Date());
                monitorPointAlertMapper.updateById(existing);
                return;
            }
        }
        MonitorPointAlert alert = new MonitorPointAlert()
                .setEquipmentId(equipmentId)
                .setAlertType(alertType)
                .setMonitorAlertType("1")
                .setContent(content)
                .setMonitorData(value.toPlainString())
                .setMonitorLog(alarm.getAlarmContent())
                .setCreateTime(createTime);
        monitorPointAlertMapper.insert(alert);
    }

    @Transactional
    public Alarm handle(Long id, AlarmHandleReq req, String username) {
        Alarm alarm = getById(id);
        if (alarm == null) {
            throw new BusinessException(404, "报警不存在");
        }
        if (!"OPEN".equals(alarm.getStatus())) {
            throw new BusinessException("该报警已处理或已忽略，不能重复处理");
        }
        LocalDateTime now = LocalDateTime.now();
        alarm.setStatus("HANDLED");
        alarm.setHandler(username);
        alarm.setHandleTime(now);
        alarm.setHandleRemark(req.getHandleRemark());
        alarm.setUpdateTime(now);
        updateById(alarm);
        addHandleRecord(alarm, "HANDLE", req.getHandleRemark(), username, now);
        return alarm;
    }

    @Transactional
    public Alarm ignore(Long id, AlarmHandleReq req, String username) {
        Alarm alarm = getById(id);
        if (alarm == null) {
            throw new BusinessException(404, "报警不存在");
        }
        if (!"OPEN".equals(alarm.getStatus())) {
            throw new BusinessException("该报警已处理或已忽略，不能重复操作");
        }
        LocalDateTime now = LocalDateTime.now();
        alarm.setStatus("IGNORED");
        alarm.setHandler(username);
        alarm.setHandleTime(now);
        alarm.setHandleRemark(req.getHandleRemark() == null ? "确认误报/测试数据" : req.getHandleRemark());
        alarm.setUpdateTime(now);
        updateById(alarm);
        addHandleRecord(alarm, "IGNORE", alarm.getHandleRemark(), username, now);
        return alarm;
    }

    public Map<String, Object> stats() {
        long total = count();
        long open = lambdaQuery().eq(Alarm::getStatus, "OPEN").count();
        long handled = lambdaQuery().eq(Alarm::getStatus, "HANDLED").count();
        long ignored = lambdaQuery().eq(Alarm::getStatus, "IGNORED").count();
        Map<String, Long> byLevel = new LinkedHashMap<>();
        for (String level : List.of("CRITICAL", "HIGH", "MEDIUM", "LOW")) {
            byLevel.put(level, lambdaQuery().eq(Alarm::getAlarmLevel, level).eq(Alarm::getStatus, "OPEN").count());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("open", open);
        result.put("handled", handled);
        result.put("ignored", ignored);
        result.put("openByLevel", byLevel);
        result.put("mergeWindowMinutes", mergeWindowMinutes);
        return result;
    }

    public List<Alarm> latestOpen(int limit) {
        List<Alarm> list = lambdaQuery().eq(Alarm::getStatus, "OPEN")
                .orderByDesc(Alarm::getLastAlarmTime).last("LIMIT " + Math.max(1, Math.min(limit, 50))).list();
        enrich(list);
        return list;
    }

    private void addHandleRecord(Alarm alarm, String type, String desc, String username, LocalDateTime time) {
        AlarmHandleRecord record = new AlarmHandleRecord();
        record.setAlarmId(alarm.getId());
        record.setAlarmNo(alarm.getAlarmNo());
        record.setHandleType(type);
        record.setHandleDesc(desc);
        record.setHandler(username);
        record.setHandleTime(time);
        record.setCreateTime(time);
        handleRecordMapper.insert(record);
    }

    private String generateAlarmNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "AL" + time + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String buildThresholdDesc(MonitorPoint point) {
        String unit = point.getUnit() == null ? "" : point.getUnit();
        if (point.getThresholdMin() != null && point.getThresholdMax() != null) {
            return "允许范围 " + point.getThresholdMin() + "~" + point.getThresholdMax() + unit;
        }
        if (point.getThresholdMax() != null) {
            return "上限 " + point.getThresholdMax() + unit;
        }
        if (point.getThresholdMin() != null) {
            return "下限 " + point.getThresholdMin() + unit;
        }
        return "阈值未配置";
    }

    private void enrich(List<Alarm> alarms) {
        if (alarms.isEmpty()) {
            return;
        }
        Map<Long, Device> devices = new LinkedHashMap<>();
        Map<Long, String> locations = new LinkedHashMap<>();
        for (Alarm alarm : alarms) {
            Device device = devices.computeIfAbsent(alarm.getDeviceId(), id -> id == null ? null : deviceMapper.selectById(id));
            if (device != null) {
                alarm.setDeviceName(device.getDeviceName());
                if (device.getLocationId() != null) {
                    String locationName = locations.computeIfAbsent(device.getLocationId(), lid -> {
                        DeviceLocation loc = locationMapper.selectById(lid);
                        return loc == null ? null : loc.getName();
                    });
                    alarm.setLocationName(locationName);
                }
            }
        }
    }
}