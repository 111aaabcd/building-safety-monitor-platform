package com.example.safety.tcp.handle;

import com.example.safety.aicameraserver.UpdateOperationEnum;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.entity.build.ElevatorData;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.entity.build.ElevatorWorkInfo;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.mapper.ElevatorDataMapper;
import com.example.safety.mapper.ElevatorInfoMapper;
import com.example.safety.mapper.ElevatorWorkInfoMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 任务 4-3 升降机数据处理：
 * 1) properties 含 startTime 写 elevator_work；
 * 2) properties 含 monitorTime 写 elevator_data，并做超重/超速/角度偏转报警判断与 15 分钟合并；
 * 3) 报警规则：重量/速度 >90% 预警、>110% 报警；|xAngle| 或 |yAngle| >5° 预警、>8° 报警。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ElevatorInfoDataProcessHandle extends DeviceDataProcessHandle<ElevatorInfo> {
    private final ElevatorInfoMapper elevatorInfoMapper;
    private final ElevatorWorkInfoMapper elevatorWorkInfoMapper;
    private final ElevatorDataMapper elevatorDataMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;
    private final AlertMergeStore mergeStore;
    private final ObjectMapper objectMapper;

    @EventListener(ApplicationReadyEvent.class)
    @Override
    public void init() {
        dataMap.clear();
        List<ElevatorInfo> elevators = elevatorInfoMapper.getAllElevator();
        for (ElevatorInfo elevator : elevators) {
            if (elevator.getPlatformEqCode() != null && !elevator.getPlatformEqCode().isBlank()) {
                dataMap.put(elevator.getPlatformEqCode(), elevator);
            }
        }
        log.info("升降机数据处理句柄初始化完成，加载设备 {} 台", dataMap.size());
    }

    @Override
    public void processData(DeviceReportDTO data) {
        if (data == null || data.getCode() == null) {
            return;
        }
        ElevatorInfo elevator = dataMap.get(data.getCode());
        if (elevator == null) {
            log.debug("升降机上报设备对接码未匹配，忽略：{}", data.getCode());
            return;
        }
        Map<String, Object> properties = data.getProperties();
        if (properties == null || properties.isEmpty()) {
            return;
        }
        if (properties.containsKey("startTime")) {
            ElevatorWorkInfo workInfo = objectMapper.convertValue(properties, ElevatorWorkInfo.class);
            workInfo.setAssetId(elevator.getAssetId());
            if (workInfo.getCreateTime() == null) {
                workInfo.setCreateTime(new Date());
            }
            elevatorWorkInfoMapper.insert(workInfo);
        } else if (properties.containsKey("monitorTime")) {
            ElevatorData elevatorData = objectMapper.convertValue(properties, ElevatorData.class);
            elevatorData.setAssetId(elevator.getAssetId());
            if (elevatorData.getMonitorTime() == null) {
                elevatorData.setMonitorTime(new Date());
            }
            elevatorDataMapper.insert(elevatorData);
            checkOverWeight(elevatorData, elevator);
            checkOverSpeed(elevatorData, elevator);
            checkAngleDeviation(elevatorData);
        }
    }

    public void checkOverWeight(ElevatorData elevatorData, ElevatorInfo elevatorInfo) {
        if (elevatorData.getWeight() == null || elevatorInfo.getRatedWeight() == null) {
            return;
        }
        double weight = elevatorData.getWeight();
        double rated = elevatorInfo.getRatedWeight();
        String time = String.valueOf(elevatorData.getMonitorTime());
        String warningLog = String.format("超重预警：时间:%s，当前重量：%s，额定重量：%s\r\n", time, weight, rated);
        String alarmLog = String.format("超重报警：时间:%s，当前重量：%s，额定重量：%s\r\n", time, weight, rated);
        handleThreshold(elevatorData.getAssetId(), "ELEVATOR_OVER_WEIGHT:" + elevatorData.getAssetId(), "3",
                "超重预警", "超重报警", warningLog, alarmLog,
                String.valueOf(weight), weight, rated * 0.9, rated * 1.1);
    }

    public void checkOverSpeed(ElevatorData elevatorData, ElevatorInfo elevatorInfo) {
        if (elevatorData.getSpeed() == null || elevatorInfo.getAscendingSpeed() == null) {
            return;
        }
        double speed = elevatorData.getSpeed();
        double rated = elevatorInfo.getAscendingSpeed();
        String time = String.valueOf(elevatorData.getMonitorTime());
        String warningLog = String.format("超速预警：时间:%s，当前速度：%s，额定起升速度：%s\r\n", time, speed, rated);
        String alarmLog = String.format("超速报警：时间:%s，当前速度：%s，额定起升速度：%s\r\n", time, speed, rated);
        handleThreshold(elevatorData.getAssetId(), "ELEVATOR_OVER_SPEED:" + elevatorData.getAssetId(), "3",
                "超速预警", "超速报警", warningLog, alarmLog,
                String.valueOf(speed), speed, rated * 0.9, rated * 1.1);
    }

    public void checkAngleDeviation(ElevatorData elevatorData) {
        if (elevatorData.getXAngle() == null && elevatorData.getYAngle() == null) {
            return;
        }
        double x = elevatorData.getXAngle() == null ? 0 : Math.abs(elevatorData.getXAngle());
        double y = elevatorData.getYAngle() == null ? 0 : Math.abs(elevatorData.getYAngle());
        double maxAngle = Math.max(x, y);
        String time = String.valueOf(elevatorData.getMonitorTime());
        String dataText = String.format("x轴角度：%s，y轴角度：%s", elevatorData.getXAngle(), elevatorData.getYAngle());
        String warningLog = String.format("角度偏差预警：时间:%s，x轴角度：%s，y轴角度：%s\r\n",
                time, elevatorData.getXAngle(), elevatorData.getYAngle());
        String alarmLog = String.format("角度偏差报警：时间:%s，x轴角度：%s，y轴角度：%s\r\n",
                time, elevatorData.getXAngle(), elevatorData.getYAngle());
        handleThreshold(elevatorData.getAssetId(), "ELEVATOR_ANGLE:" + elevatorData.getAssetId(), "3",
                "角度偏差预警", "角度偏差报警", warningLog, alarmLog,
                dataText, maxAngle, 5.0, 8.0);
    }

    private void handleThreshold(Integer assetId, String storeKey, String monitorAlertType,
                                 String warningContent, String alarmContent,
                                 String warningLog, String alarmLog,
                                 String monitorData, double value, double warningThreshold, double alarmThreshold) {
        boolean warning = value > warningThreshold;
        boolean alarm = value > alarmThreshold;
        Integer existingId = mergeStore.get(storeKey);
        MonitorPointAlert existing = existingId == null ? null : monitorPointAlertMapper.selectById(existingId);
        if (existingId != null && existing == null) {
            mergeStore.remove(storeKey);
        }
        Date now = new Date();
        if (warning) {
            if (existing == null) {
                MonitorPointAlert pointAlert = new MonitorPointAlert()
                        .setEquipmentId(assetId)
                        .setCreateTime(now)
                        .setUpdateTime(now)
                        .setAlertType(alarm ? "1" : "0")
                        .setMonitorAlertType(monitorAlertType)
                        .setContent(alarm ? alarmContent : warningContent)
                        .setMonitorLog(alarm ? alarmLog : warningLog)
                        .setMonitorData(monitorData);
                monitorPointAlertMapper.insert(pointAlert);
                mergeStore.put(storeKey, pointAlert.getId());
            } else {
                if (alarm) {
                    existing.setAlertType("1");
                    existing.setContent(alarmContent);
                }
                String append = alarm ? alarmLog : warningLog;
                existing.setMonitorLog((existing.getMonitorLog() == null ? "" : existing.getMonitorLog()) + append);
                existing.setMonitorData(monitorData);
                existing.setUpdateTime(now);
                monitorPointAlertMapper.updateById(existing);
                mergeStore.put(storeKey, existing.getId());
            }
        } else {
            if (existing != null) {
                existing.setRecoveryData(monitorData);
                existing.setRecoveryTime(now);
                existing.setUpdateTime(now);
                monitorPointAlertMapper.updateById(existing);
            }
            mergeStore.remove(storeKey);
        }
    }

    /** 设备新增/更新/删除同步入口，供 DeviceService 调用。 */
    public void syncElevator(ElevatorInfo info, String oldCode, UpdateOperationEnum operation) {
        if (operation == UpdateOperationEnum.DELETE) {
            update(null, oldCode, UpdateOperationEnum.DELETE);
            return;
        }
        if (oldCode != null && !oldCode.equals(info.getPlatformEqCode())) {
            update(null, oldCode, UpdateOperationEnum.DELETE);
        }
        update(info, info.getPlatformEqCode(), operation);
    }
}