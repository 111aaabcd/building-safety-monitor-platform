package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.PageResult;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceOnlineRecord;
import com.example.safety.mapper.DeviceOnlineRecordMapper;
import com.example.safety.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeviceOnlineService extends ServiceImpl<DeviceOnlineRecordMapper, DeviceOnlineRecord> {
    private final DeviceMapper deviceMapper;

    public void record(Device device, String eventType, String source, String message) {
        DeviceOnlineRecord record = new DeviceOnlineRecord();
        record.setDeviceId(device.getId());
        record.setDeviceCode(device.getDeviceCode());
        record.setEventType(eventType);
        record.setEventTime(LocalDateTime.now());
        record.setSource(source == null ? "SYSTEM" : source);
        record.setMessage(message);
        record.setCreateTime(LocalDateTime.now());
        save(record);
    }

    public PageResult<DeviceOnlineRecord> pageRecords(Long deviceId, String deviceCode, String eventType,
                                                       long page, long size) {
        LambdaQueryWrapper<DeviceOnlineRecord> wrapper = new LambdaQueryWrapper<>();
        if (deviceId != null) {
            wrapper.eq(DeviceOnlineRecord::getDeviceId, deviceId);
        }
        if (deviceCode != null && !deviceCode.isBlank()) {
            wrapper.like(DeviceOnlineRecord::getDeviceCode, deviceCode.trim());
        }
        if (eventType != null && !eventType.isBlank()) {
            wrapper.eq(DeviceOnlineRecord::getEventType, eventType);
        }
        wrapper.orderByDesc(DeviceOnlineRecord::getEventTime).orderByDesc(DeviceOnlineRecord::getId);
        Page<DeviceOnlineRecord> result = page(new Page<>(page, size), wrapper);
        for (DeviceOnlineRecord record : result.getRecords()) {
            Device device = deviceMapper.selectById(record.getDeviceId());
            if (device != null) {
                record.setDeviceName(device.getDeviceName());
            }
        }
        return PageResult.of(result);
    }
}