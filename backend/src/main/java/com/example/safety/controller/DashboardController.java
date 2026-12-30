package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.entity.Alarm;
import com.example.safety.entity.Camera;
import com.example.safety.entity.Device;
import com.example.safety.entity.MonitorData;
import com.example.safety.service.AlarmService;
import com.example.safety.service.CameraService;
import com.example.safety.service.DeviceService;
import com.example.safety.service.MonitorDataService;
import com.example.safety.service.MonitorPointService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DeviceService deviceService;
    private final MonitorPointService pointService;
    private final MonitorDataService monitorDataService;
    private final AlarmService alarmService;
    private final CameraService cameraService;

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        long deviceTotal = deviceService.count();
        long online = deviceService.lambdaQuery().eq(Device::getStatus, "ONLINE").count();
        long offline = deviceService.lambdaQuery().eq(Device::getStatus, "OFFLINE").count();
        long alarmDevices = deviceService.lambdaQuery().eq(Device::getStatus, "ALARM").count();
        long points = pointService.count();
        long cameras = cameraService.count();
        long todayData = monitorDataService.lambdaQuery()
                .ge(MonitorData::getCollectTime, LocalDate.now().atStartOfDay()).count();
        long openAlarms = alarmService.lambdaQuery().eq(Alarm::getStatus, "OPEN").count();
        long totalAlarms = alarmService.count();

        List<Alarm> recentAlarms = alarmService.latestOpen(5);
        List<MonitorData> recentData = monitorDataService.lambdaQuery()
                .orderByDesc(MonitorData::getCollectTime).last("LIMIT 20").list();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("deviceTotal", deviceTotal);
        data.put("deviceOnline", online);
        data.put("deviceOffline", offline);
        data.put("deviceAlarm", alarmDevices);
        data.put("monitorPointTotal", points);
        data.put("cameraTotal", cameras);
        data.put("todayDataCount", todayData);
        data.put("openAlarmCount", openAlarms);
        data.put("totalAlarmCount", totalAlarms);
        data.put("recentAlarms", recentAlarms);
        data.put("recentData", recentData);
        data.put("alarmStats", alarmService.stats());
        return ApiResponse.ok(data);
    }
}