package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.common.PageResult;
import com.example.safety.dto.IngestResult;
import com.example.safety.dto.MonitorDataReq;
import com.example.safety.entity.MonitorData;
import com.example.safety.service.MonitorDataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/monitor-data")
@RequiredArgsConstructor
public class MonitorDataController {
    private final MonitorDataService monitorDataService;

    @GetMapping
    public ApiResponse<PageResult<MonitorData>> page(@RequestParam(required = false) Long deviceId,
                                                     @RequestParam(required = false) String metricCode,
                                                     @RequestParam(required = false) Integer alarmFlag,
                                                     @RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(monitorDataService.pageData(deviceId, metricCode, alarmFlag, page, size));
    }

    /**
     * HTTP 上报入口，与 Netty TCP 入口共用同一套解析、入库、阈值报警、报警合并逻辑。
     */
    @PostMapping("/report")
    public ApiResponse<IngestResult> report(@Valid @RequestBody MonitorDataReq req) {
        IngestResult result = monitorDataService.ingest(req, req.getRawMessage() == null ? "HTTP" : req.getRawMessage());
        String message = !result.alarmTriggered() ? "数据上报成功"
                : (result.merged() ? "数据上报成功，已合并到最近未处理报警" : "数据上报成功，触发新报警");
        return ApiResponse.ok(message, result);
    }

    @PostMapping("/simulate/{pointId}")
    public ApiResponse<IngestResult> simulate(@PathVariable Long pointId,
                                              @RequestParam(defaultValue = "false") boolean triggerAlarm) {
        IngestResult result = monitorDataService.simulate(pointId, triggerAlarm);
        String message = !result.alarmTriggered() ? "已模拟一条正常数据"
                : (result.merged() ? "已模拟超限数据，报警已合并" : "已模拟超限数据，触发新报警");
        return ApiResponse.ok(message, result);
    }
}