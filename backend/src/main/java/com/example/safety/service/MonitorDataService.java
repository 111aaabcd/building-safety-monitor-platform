package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.common.PageResult;
import com.example.safety.dto.IngestResult;
import com.example.safety.dto.MonitorDataReq;
import com.example.safety.entity.Alarm;
import com.example.safety.entity.Device;
import com.example.safety.entity.MonitorData;
import com.example.safety.entity.MonitorPoint;
import com.example.safety.mapper.MonitorDataMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class MonitorDataService extends ServiceImpl<MonitorDataMapper, MonitorData> {
    private final DeviceService deviceService;
    private final MonitorPointService monitorPointService;
    private final AlarmService alarmService;

    public PageResult<MonitorData> pageData(Long deviceId, String metricCode, Integer alarmFlag, long page, long size) {
        LambdaQueryWrapper<MonitorData> wrapper = new LambdaQueryWrapper<>();
        if (deviceId != null) {
            wrapper.eq(MonitorData::getDeviceId, deviceId);
        }
        if (metricCode != null && !metricCode.isBlank()) {
            wrapper.eq(MonitorData::getMetricCode, metricCode.trim());
        }
        if (alarmFlag != null) {
            wrapper.eq(MonitorData::getAlarmFlag, alarmFlag);
        }
        wrapper.orderByDesc(MonitorData::getCollectTime).orderByDesc(MonitorData::getId);
        Page<MonitorData> result = page(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    @Transactional
    public IngestResult ingest(MonitorDataReq req, String rawMessage) {
        if (req == null || req.getDeviceCode() == null || req.getDeviceCode().isBlank()) {
            throw new BusinessException("设备编码不能为空");
        }
        if (req.getValue() == null) {
            throw new BusinessException("监测值不能为空");
        }
        Device device = deviceService.getByCode(req.getDeviceCode().trim());
        if (device == null) {
            throw new BusinessException(404, "设备编码不存在：" + req.getDeviceCode());
        }
        deviceService.markOnline(device.getDeviceCode(), "DATA_REPORT", "设备上报监测数据");

        MonitorPoint point = resolvePoint(device, req);
        if (point == null) {
            throw new BusinessException(404, "未找到匹配的监测点配置");
        }
        LocalDateTime collectTime = req.getCollectTime() == null ? LocalDateTime.now() : req.getCollectTime();
        BigDecimal value = req.getValue();

        MonitorData data = new MonitorData();
        data.setDeviceId(device.getId());
        data.setDeviceCode(device.getDeviceCode());
        data.setPointId(point.getId());
        data.setPointCode(point.getPointCode());
        data.setMetricCode(point.getMetricCode());
        data.setMetricValue(value);
        data.setUnit(point.getUnit());
        data.setCollectTime(collectTime);
        data.setAlarmFlag(0);
        data.setRawMessage(rawMessage == null ? req.getRawMessage() : rawMessage);
        data.setCreateTime(LocalDateTime.now());

        boolean exceeded = isExceeded(point, value);
        Alarm alarm = null;
        boolean merged = false;
        if (exceeded) {
            alarm = alarmService.createOrMerge(point, device, value, collectTime);
            merged = alarm.getMergeCount() != null && alarm.getMergeCount() > 1;
            data.setAlarmFlag(1);
            data.setAlarmId(alarm.getId());
        }
        save(data);
        return new IngestResult(data, alarm, exceeded, merged);
    }

    /**
     * 演示用：按监测点阈值生成一条正常值或超限值，走与 TCP 上报相同的入库/报警/合并逻辑。
     */
    @Transactional
    public IngestResult simulate(Long pointId, boolean triggerAlarm) {
        MonitorPoint point = monitorPointService.getById(pointId);
        if (point == null) {
            throw new BusinessException(404, "监测点不存在");
        }
        Device device = deviceService.getById(point.getDeviceId());
        if (device == null) {
            throw new BusinessException(404, "监测点所属设备不存在");
        }
        BigDecimal value = buildSimulatedValue(point, triggerAlarm);
        MonitorDataReq req = new MonitorDataReq();
        req.setDeviceCode(device.getDeviceCode());
        req.setPointId(point.getId());
        req.setPointCode(point.getPointCode());
        req.setMetricCode(point.getMetricCode());
        req.setValue(value);
        req.setCollectTime(LocalDateTime.now());
        req.setRawMessage("SIMULATE");
        return ingest(req, "SIMULATE");
    }

    private MonitorPoint resolvePoint(Device device, MonitorDataReq req) {
        if (req.getPointId() != null) {
            MonitorPoint point = monitorPointService.getById(req.getPointId());
            if (point == null || !device.getId().equals(point.getDeviceId())) {
                throw new BusinessException("监测点不存在或不属于该设备");
            }
            return point;
        }
        if (req.getPointCode() != null && !req.getPointCode().isBlank()) {
            MonitorPoint point = monitorPointService.getByCode(req.getPointCode().trim());
            if (point == null || !device.getId().equals(point.getDeviceId())) {
                throw new BusinessException("监测点编码不存在或不属于该设备");
            }
            return point;
        }
        if (req.getMetricCode() != null && !req.getMetricCode().isBlank()) {
            List<MonitorPoint> points = monitorPointService.findEnabledByDeviceAndMetric(device.getId(), req.getMetricCode().trim());
            return points.isEmpty() ? null : points.get(0);
        }
        return null;
    }

    private boolean isExceeded(MonitorPoint point, BigDecimal value) {
        if (point.getEnabled() == null || point.getEnabled() != 1) {
            return false;
        }
        if (point.getThresholdMin() != null && value.compareTo(point.getThresholdMin()) < 0) {
            return true;
        }
        return point.getThresholdMax() != null && value.compareTo(point.getThresholdMax()) > 0;
    }

    private BigDecimal buildSimulatedValue(MonitorPoint point, boolean triggerAlarm) {
        BigDecimal min = point.getThresholdMin();
        BigDecimal max = point.getThresholdMax();
        if (triggerAlarm) {
            if (max != null) {
                return max.add(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(1.5, 6.5))).setScale(2, RoundingMode.HALF_UP);
            }
            if (min != null) {
                return min.subtract(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(1.5, 6.5))).setScale(2, RoundingMode.HALF_UP);
            }
            return BigDecimal.valueOf(100);
        }
        if (min != null && max != null) {
            double ratio = ThreadLocalRandom.current().nextDouble(0.25, 0.75);
            return min.add(max.subtract(min).multiply(BigDecimal.valueOf(ratio))).setScale(2, RoundingMode.HALF_UP);
        }
        if (max != null) {
            return max.multiply(BigDecimal.valueOf(0.6)).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(10, 80)).setScale(2, RoundingMode.HALF_UP);
    }
}