package com.example.safety.controller.environment;

import com.example.safety.common.Result;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.service.EnvironmentMonitorPointService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 任务 5-1 环境监测点管理接口。
 * 监测项固定（温度、湿度、风速、噪声、TSP、PM10、PM2.5），仅提供列表与按 ID 更新，不提供新增/删除。
 */
@RestController
@RequestMapping({"/environmentMonitorPoint", "/api/environmentMonitorPoint"})
@RequiredArgsConstructor
public class EnvironmentMonitorPointController {
    private final EnvironmentMonitorPointService environmentMonitorPointService;

    @PostMapping("/list")
    public Result<List<EnvironmentMonitorPoint>> list() {
        return Result.ok(environmentMonitorPointService.listPoints());
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody EnvironmentMonitorPoint environmentMonitorPoint) {
        environmentMonitorPointService.updatePoint(environmentMonitorPoint);
        return Result.ok();
    }
}