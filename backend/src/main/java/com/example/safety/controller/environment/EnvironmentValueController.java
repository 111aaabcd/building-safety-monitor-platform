package com.example.safety.controller.environment;

import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.entity.environment.param.EnvironmentValueParam;
import com.example.safety.service.EnvironmentValueService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 任务 5-1 环境监测值接口：环境信息综合查询（大屏）与环境监测值分页查询。
 */
@RestController
@RequestMapping({"/environmentValue", "/api/environmentValue"})
@RequiredArgsConstructor
public class EnvironmentValueController {
    private final EnvironmentValueService environmentValueService;

    @PostMapping("/getEnvironmentInfo")
    public Result<Map<String, Object>> getEnvironmentInfo() {
        return Result.ok(environmentValueService.getEnvironmentInfo());
    }

    @PostMapping("/list")
    public Result<BPage<EnvironmentValue>> list(@RequestBody(required = false) EnvironmentValueParam environmentValueParam) {
        return Result.ok(environmentValueService.selectByPage(environmentValueParam));
    }
}