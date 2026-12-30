package com.example.safety.tcp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.mapper.DeviceLocationMapper;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.SpraySystemMapper;
import com.example.safety.service.BuildTypeResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务 5-4 喷淋设备调用服务：
 * 1) 环境监测点触发：环境实时监测值大于 startSprayValue 开启同区域喷淋设备，小于 closeSprayValue 关闭；
 * 2) 定时任务触发：由 SprayTaskScheduler 在任务时间点调用 processTaskSpray 开启/关闭指定位置喷淋设备；
 * 3) 通过 TcpDeviceChannelRegistry 找到设备 TCP 连接下发 {status:control, message:open|close, timestamp:...}；
 * 4) 每次动作写入 spray_system 记录；设备不在线时记录 operationType=2（操作异常）并注明设备离线；
 * 5) 进程内状态表避免同一设备重复下发相同指令（如持续超标不会反复开启）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpraySystemDataProcessService {
    private static final String STATE_ON = "ON";
    private static final String STATE_OFF = "OFF";
    private static final String STATE_OFFLINE_ON = "OFFLINE_ON";
    private static final String STATE_OFFLINE_OFF = "OFFLINE_OFF";

    private final SpraySystemMapper spraySystemMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceLocationMapper deviceLocationMapper;
    private final BuildTypeResolver buildTypeResolver;
    private final TcpDeviceChannelRegistry channelRegistry;

    /** key = 喷淋设备 device.id，value = ON/OFF/OFFLINE_ON/OFFLINE_OFF，用于避免重复调用。 */
    private final Map<Integer, String> deviceStates = new ConcurrentHashMap<>();

    /**
     * 监测点触发：仅当监测点配置 isSpraySystem=1 且监测值越过开/关喷淋阈值时触发。
     */
    public void processSpraySystemData(EnvironmentMonitorPoint point, Double value) {
        if (point == null || value == null) {
            return;
        }
        if (!"1".equals(point.getIsSpraySystem())) {
            return;
        }
        if (point.getStartSprayValue() != null && value > point.getStartSprayValue()) {
            setSprinkler(point, 1, value);
        } else if (point.getCloseSprayValue() != null && value < point.getCloseSprayValue()) {
            setSprinkler(point, 0, value);
        }
    }

    private void setSprinkler(EnvironmentMonitorPoint point, int status, double value) {
        Device envDevice = findDeviceByCode(point.getDeviceCode());
        if (envDevice == null || envDevice.getLocationId() == null) {
            log.warn("环境监测点 {} 未关联到设备/位置，无法触发喷淋", point.getPointCode());
            return;
        }
        int locationId = envDevice.getLocationId().intValue();
        List<Device> sprinklers = findSprinklers(locationId);
        if (sprinklers.isEmpty()) {
            log.warn("位置 {} 没有喷淋设备，无法执行监测点 {} 触发的喷淋动作", locationId, point.getPointCode());
            return;
        }
        String phase = String.format("监测点[%s]当前值 %s %s喷淋阈值", point.getPointName(), value,
                status == 1 ? "超过开启" : "低于关闭");
        for (Device sprinkler : sprinklers) {
            execute(sprinkler, status, "1", point.getId(), locationId, phase, "监测点触发");
        }
    }

    /**
     * 定时任务触发：开启/关闭任务位置下全部启用喷淋设备。
     */
    public void processTaskSpray(SprayTask task, int status) {
        if (task == null || task.getLocationId() == null) {
            return;
        }
        int locationId = task.getLocationId();
        List<Device> sprinklers = findSprinklers(locationId);
        if (sprinklers.isEmpty()) {
            log.warn("喷淋任务[{}]位置 {} 没有喷淋设备", task.getTaskName(), locationId);
            return;
        }
        String phase = String.format("喷淋任务[%s]定时%s", task.getTaskName(), status == 1 ? "开启" : "关闭");
        for (Device sprinkler : sprinklers) {
            execute(sprinkler, status, "2", null, locationId, phase, "喷淋任务触发");
        }
    }

    private void execute(Device sprinkler, int status, String triggerType, Integer monitorPointId,
                         int locationId, String reasonPrefix, String triggerLabel) {
        int deviceId = sprinkler.getId().intValue();
        String desired = status == 1 ? STATE_ON : STATE_OFF;
        String current = deviceStates.get(deviceId);
        // 已经是目标状态则不重复调用（设备离线失败状态不视为已到位，重新上线后会再次尝试）
        if (desired.equals(current)) {
            return;
        }
        String deviceCode = sprinkler.getDeviceCode();
        boolean online = deviceCode != null && channelRegistry.isOnline(deviceCode);
        Date now = new Date();
        if (online) {
            String command = String.format("{status:control, message:%s, timestamp:%d}",
                    status == 1 ? "open" : "close", System.currentTimeMillis());
            if (channelRegistry.send(deviceCode, command)) {
                deviceStates.put(deviceId, desired);
                String reason = String.format("%s，%s喷淋设备%s", reasonPrefix, triggerLabel,
                        status == 1 ? "开启" : "关闭");
                insertRecord(monitorPointId, locationId, deviceId, triggerType, String.valueOf(status), reason, now);
                log.info("喷淋指令已下发：设备 {}，指令 {}", deviceCode, command);
                return;
            }
        }
        // 设备不在线或发送失败：记录操作异常，避免重复刷同类失败记录
        String failedState = status == 1 ? STATE_OFFLINE_ON : STATE_OFFLINE_OFF;
        if (failedState.equals(current)) {
            return;
        }
        deviceStates.put(deviceId, failedState);
        String reason = String.format("喷淋执行失败，设备ID：%s,设备名：%s，原因：设备离线", deviceId, sprinkler.getDeviceName());
        insertRecord(monitorPointId, locationId, deviceId, triggerType, "2", reason, now);
        log.warn("喷淋设备 {} 不在线，无法下发{}指令，已记录操作异常", deviceCode, status == 1 ? "开启" : "关闭");
    }

    private void insertRecord(Integer monitorPointId, int locationId, int deviceId, String triggerType,
                              String operationType, String reason, Date operationTime) {
        SpraySystem record = new SpraySystem()
                .setMonitorPointId(monitorPointId)
                .setLocationId(locationId)
                .setEquipmentId(deviceId)
                .setTriggerType(triggerType)
                .setOperationType(operationType)
                .setOperationReason(reason)
                .setOperationTime(operationTime);
        spraySystemMapper.insert(record);
    }

    private Device findDeviceByCode(String deviceCode) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return null;
        }
        List<Device> list = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getDeviceCode, deviceCode.trim()).last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    private List<Device> findSprinklers(int locationId) {
        List<Device> list = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getLocationId, (long) locationId));
        List<Device> result = new ArrayList<>();
        for (Device device : list) {
            if (buildTypeResolver.isSprinkler(device.getTypeId())) {
                result.add(device);
            }
        }
        return result;
    }

    /** 清空设备运行状态（测试/演示重置用）。 */
    public void resetStates() {
        deviceStates.clear();
    }
}