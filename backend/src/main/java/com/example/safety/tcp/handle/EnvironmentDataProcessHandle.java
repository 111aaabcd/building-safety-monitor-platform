package com.example.safety.tcp.handle;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.entity.Device;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.EnvironmentMonitorPointMapper;
import com.example.safety.mapper.EnvironmentValueMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.tcp.SpraySystemDataProcessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 任务 5-2 环境数据处理句柄：
 * 1) TCP properties 报文中与环境监测点编号（pm25、pm10、noise、temp、humidity、wind、tsp 及其别名）匹配的数值写入 environment_value；
 * 2) 写入 real_time 数据后按监测点阈值判断：超报警上限/低于报警下限为报警（alertType=1），超预警上限/低于预警下限为预警（alertType=0），
 *    写入 monitor_point_alert（monitorAlertType=4），同一监测点 15 分钟内合并为一条，恢复正常写 recoveryData/recoveryTime 并结束合并；
 * 3) 任务 5-4：写入实时数据后调用喷淋联动服务，监测值越过喷淋开/关阈值时控制同区域喷淋设备。
 * 为保证“TCP 返回成功即可查询数据与报警”，处理采用同步执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvironmentDataProcessHandle extends DeviceDataProcessHandle<EnvironmentMonitorPoint> {
    /** 常见字段别名 -> 规范监测点编码（规范编码：temp/humidity/wind/noise/tsp/pm10/pm25）。 */
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("temperature", "temp"),
            Map.entry("hum", "humidity"),
            Map.entry("wind_speed", "wind"),
            Map.entry("windspeed", "wind"),
            Map.entry("wind_speed_mps", "wind"),
            Map.entry("pm2.5", "pm25"),
            Map.entry("pm2_5", "pm25"),
            Map.entry("pm25_value", "pm25")
    );

    private final EnvironmentMonitorPointMapper environmentMonitorPointMapper;
    private final EnvironmentValueMapper environmentValueMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;
    private final DeviceMapper deviceMapper;
    private final AlertMergeStore alertMergeStore;
    private final SpraySystemDataProcessService spraySystemDataProcessService;

    @EventListener(ApplicationReadyEvent.class)
    @Override
    public void init() {
        dataMap.clear();
        List<EnvironmentMonitorPoint> points = environmentMonitorPointMapper.selectList(null);
        for (EnvironmentMonitorPoint point : points) {
            if (point.getPointCode() != null && !point.getPointCode().isBlank()) {
                dataMap.put(point.getPointCode().trim().toLowerCase(Locale.ROOT), point);
            }
        }
        log.info("环境数据处理句柄初始化完成，加载监测点 {} 个", dataMap.size());
    }

    /** 监测点阈值/喷淋参数修改后刷新缓存。 */
    public void refresh(EnvironmentMonitorPoint point) {
        if (point == null || point.getPointCode() == null) {
            return;
        }
        dataMap.put(point.getPointCode().trim().toLowerCase(Locale.ROOT), point);
    }

    @Override
    public void processData(DeviceReportDTO data) {
        if (data == null || data.getCode() == null || data.getProperties() == null || data.getProperties().isEmpty()) {
            return;
        }
        Device device = findDevice(data.getCode());
        Integer assetId = device == null || device.getId() == null ? null : device.getId().intValue();
        int equipmentId = assetId == null ? 0 : assetId;
        Date now = new Date();
        for (Map.Entry<String, Object> entry : data.getProperties().entrySet()) {
            EnvironmentMonitorPoint point = resolvePoint(entry.getKey());
            if (point == null) {
                continue;
            }
            Double value = toDouble(entry.getValue());
            if (value == null) {
                continue;
            }
            EnvironmentValue environmentValue = new EnvironmentValue()
                    .setMonitorPointCode(point.getPointCode())
                    .setAssetId(assetId)
                    .setValue(value)
                    .setMonitorTime(now)
                    .setDateType("real_time");
            environmentValueMapper.insert(environmentValue);
            checkEnvAlarm(point, value, equipmentId, now);
            // 任务 5-4：监测点触发喷淋联动（阈值未触发时内部直接返回）
            spraySystemDataProcessService.processSpraySystemData(point, value);
        }
    }

    /** 按阈值判断环境数据状态：1 超上限报警、2 超下限报警、3 超上限预警、4 超下限预警；正常返回 null。 */
    public String judgeAlarmType(EnvironmentMonitorPoint point, double value) {
        if (point.getAlarmUpper() != null && value > point.getAlarmUpper().doubleValue()) {
            return "1";
        }
        if (point.getAlarmLower() != null && value < point.getAlarmLower().doubleValue()) {
            return "2";
        }
        if (point.getWarnUpper() != null && value > point.getWarnUpper().doubleValue()) {
            return "3";
        }
        if (point.getWarnLower() != null && value < point.getWarnLower().doubleValue()) {
            return "4";
        }
        return null;
    }

    public void checkEnvAlarm(EnvironmentMonitorPoint point, double value, int equipmentId, Date now) {
        String type = judgeAlarmType(point, value);
        String key = "ENV:" + point.getPointCode();
        Integer existingId = alertMergeStore.get(key);
        MonitorPointAlert existing = existingId == null ? null : monitorPointAlertMapper.selectById(existingId);
        if (existingId != null && existing == null) {
            alertMergeStore.remove(key);
        }
        if (type != null) {
            boolean alarm = "1".equals(type) || "2".equals(type);
            String content = point.getPointName() + (alarm ? "报警" : "预警");
            String msg = buildMessage(point, value, type);
            if (existing == null) {
                MonitorPointAlert alert = new MonitorPointAlert()
                        .setEquipmentId(equipmentId)
                        .setMonitorPointId(point.getId())
                        .setAlertType(alarm ? "1" : "0")
                        .setMonitorAlertType("4")
                        .setContent(content)
                        .setMonitorData(String.valueOf(value))
                        .setMonitorLog(msg)
                        .setCreateTime(now)
                        .setUpdateTime(now);
                monitorPointAlertMapper.insert(alert);
                alertMergeStore.put(key, alert.getId());
            } else {
                existing.setMonitorLog((existing.getMonitorLog() == null ? "" : existing.getMonitorLog()) + msg);
                existing.setMonitorData(String.valueOf(value));
                if (alarm) {
                    // 预警升级为报警
                    existing.setAlertType("1");
                    existing.setContent(content);
                }
                existing.setUpdateTime(now);
                monitorPointAlertMapper.updateById(existing);
                alertMergeStore.put(key, existing.getId());
            }
        } else if (existing != null) {
            // 数据恢复正常：记录恢复值并结束本轮合并
            existing.setRecoveryData(String.valueOf(value));
            existing.setRecoveryTime(now);
            existing.setUpdateTime(now);
            monitorPointAlertMapper.updateById(existing);
            alertMergeStore.remove(key);
        }
    }

    private String buildMessage(EnvironmentMonitorPoint point, double value, String type) {
        boolean alarm = "1".equals(type) || "2".equals(type);
        String label = switch (type) {
            case "1" -> "超上限报警";
            case "2" -> "超下限报警";
            case "3" -> "超上限预警";
            case "4" -> "超下限预警";
            default -> "";
        };
        return String.format("\r\n%s环境%s,报警类型：%s，当前值为：%s", point.getPointName(),
                alarm ? "报警" : "预警", label, value);
    }

    private EnvironmentMonitorPoint resolvePoint(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        EnvironmentMonitorPoint point = dataMap.get(normalized);
        if (point != null) {
            return point;
        }
        String canonical = ALIASES.get(normalized);
        return canonical == null ? null : dataMap.get(canonical);
    }

    private Device findDevice(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        List<Device> list = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getDeviceCode, code.trim()).last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    private Double toDouble(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        String text = String.valueOf(value).trim();
        if (text.matches("^-?(\\d+|\\d+\\.\\d+|\\.\\d+)$")) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}