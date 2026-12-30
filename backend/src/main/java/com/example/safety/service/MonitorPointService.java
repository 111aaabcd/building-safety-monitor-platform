package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.dto.MonitorPointReq;
import com.example.safety.entity.Device;
import com.example.safety.entity.MonitorPoint;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.MonitorPointMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MonitorPointService extends ServiceImpl<MonitorPointMapper, MonitorPoint> {
    private final DeviceMapper deviceMapper;

    public List<MonitorPoint> listByDevice(Long deviceId) {
        LambdaQueryWrapper<MonitorPoint> wrapper = new LambdaQueryWrapper<>();
        if (deviceId != null) {
            wrapper.eq(MonitorPoint::getDeviceId, deviceId);
        }
        wrapper.orderByDesc(MonitorPoint::getId);
        List<MonitorPoint> list = list(wrapper);
        enrich(list);
        return list;
    }

    public MonitorPoint getDetail(Long id) {
        MonitorPoint point = getById(id);
        if (point == null) {
            throw new BusinessException(404, "监测点不存在");
        }
        enrich(List.of(point));
        return point;
    }

    public MonitorPoint getByCode(String pointCode) {
        return lambdaQuery().eq(MonitorPoint::getPointCode, pointCode).one();
    }

    public List<MonitorPoint> findEnabledByDeviceAndMetric(Long deviceId, String metricCode) {
        return lambdaQuery().eq(MonitorPoint::getDeviceId, deviceId)
                .eq(MonitorPoint::getMetricCode, metricCode)
                .eq(MonitorPoint::getEnabled, 1)
                .list();
    }

    public MonitorPoint create(MonitorPointReq req) {
        if (getByCode(req.getPointCode()) != null) {
            throw new BusinessException("监测点编码已存在");
        }
        validate(req, null);
        MonitorPoint entity = new MonitorPoint();
        copy(req, entity);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        return getDetail(entity.getId());
    }

    public MonitorPoint update(Long id, MonitorPointReq req) {
        MonitorPoint entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "监测点不存在");
        }
        MonitorPoint sameCode = getByCode(req.getPointCode());
        if (sameCode != null && !sameCode.getId().equals(id)) {
            throw new BusinessException("监测点编码已存在");
        }
        validate(req, id);
        copy(req, entity);
        entity.setUpdateTime(LocalDateTime.now());
        updateById(entity);
        return getDetail(id);
    }

    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(404, "监测点不存在");
        }
        removeById(id);
    }

    private void validate(MonitorPointReq req, Long id) {
        if (deviceMapper.selectById(req.getDeviceId()) == null) {
            throw new BusinessException("所属设备不存在");
        }
        if (req.getThresholdMin() != null && req.getThresholdMax() != null
                && req.getThresholdMin().compareTo(req.getThresholdMax()) > 0) {
            throw new BusinessException("阈值下限不能大于上限");
        }
    }

    private void copy(MonitorPointReq req, MonitorPoint entity) {
        entity.setPointCode(req.getPointCode());
        entity.setPointName(req.getPointName());
        entity.setDeviceId(req.getDeviceId());
        entity.setMetricCode(req.getMetricCode());
        entity.setMetricName(req.getMetricName());
        entity.setUnit(req.getUnit());
        entity.setThresholdMin(req.getThresholdMin() == null ? null : req.getThresholdMin());
        entity.setThresholdMax(req.getThresholdMax() == null ? null : req.getThresholdMax());
        entity.setAlarmLevel(req.getAlarmLevel() == null ? "MEDIUM" : req.getAlarmLevel());
        entity.setEnabled(req.getEnabled() == null ? 1 : req.getEnabled());
        entity.setRemark(req.getRemark());
    }

    private void enrich(List<MonitorPoint> points) {
        if (points.isEmpty()) {
            return;
        }
        Map<Long, Device> devices = deviceMapper.selectList(null).stream()
                .collect(Collectors.toMap(Device::getId, d -> d));
        for (MonitorPoint point : points) {
            Device device = devices.get(point.getDeviceId());
            if (device != null) {
                point.setDeviceCode(device.getDeviceCode());
                point.setDeviceName(device.getDeviceName());
            }
        }
    }
}