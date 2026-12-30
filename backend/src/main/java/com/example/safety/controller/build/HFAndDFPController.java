package com.example.safety.controller.build;

import com.example.safety.common.Result;
import com.example.safety.entity.Device;
import com.example.safety.entity.build.MonitorValue;
import com.example.safety.service.BuildTypeResolver;
import com.example.safety.service.DeviceService;
import com.example.safety.service.MonitorPointAlertService;
import com.example.safety.service.MonitorPointValueService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 任务 4-4 高支模与深基坑专项监测接口：
 * hfList、dfpList、monitor/{id}、alarm/{id}，同时提供 /api/hfAndDfp/** 别名。
 */
@RestController
@RequestMapping({"/hfAndDfp", "/api/hfAndDfp"})
@RequiredArgsConstructor
public class HFAndDFPController {
    private final DeviceService deviceService;
    private final BuildTypeResolver typeResolver;
    private final MonitorPointValueService monitorPointValueService;
    private final MonitorPointAlertService monitorPointAlertService;

    @PostMapping("/hfList")
    public Result<List<Device>> hfList() {
        return Result.ok(deviceService.listByTypeId(typeResolver.formworkTypeId()));
    }

    @PostMapping("/dfpList")
    public Result<List<Device>> dfpList() {
        return Result.ok(deviceService.listByTypeId(typeResolver.pitTypeId()));
    }

    @PostMapping("/monitor/{id}")
    public Result<Map<String, List<MonitorValue>>> monitor(@PathVariable("id") Integer id) {
        return Result.ok(monitorPointValueService.selectMonitor(id));
    }

    @PostMapping("/alarm/{id}")
    public Result<Map<String, Object>> alarm(@PathVariable("id") Integer id) {
        return Result.ok(monitorPointAlertService.weekAlertCount(id));
    }
}