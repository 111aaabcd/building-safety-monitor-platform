package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.common.PageResult;
import com.example.safety.dto.AlarmHandleReq;
import com.example.safety.entity.Alarm;
import com.example.safety.entity.AlarmHandleRecord;
import com.example.safety.security.SecurityUtils;
import com.example.safety.service.AlarmService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alarms")
@RequiredArgsConstructor
public class AlarmController {
    private final AlarmService alarmService;

    @GetMapping
    public ApiResponse<PageResult<Alarm>> page(@RequestParam(required = false) String status,
                                               @RequestParam(required = false) String level,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(alarmService.pageAlarms(status, level, keyword, page, size));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(alarmService.stats());
    }

    @GetMapping("/{id}")
    public ApiResponse<Alarm> detail(@PathVariable Long id) {
        return ApiResponse.ok(alarmService.getDetail(id));
    }

    @GetMapping("/{id}/records")
    public ApiResponse<List<AlarmHandleRecord>> records(@PathVariable Long id) {
        return ApiResponse.ok(alarmService.records(id));
    }

    @PostMapping("/{id}/handle")
    public ApiResponse<Alarm> handle(@PathVariable Long id, @Valid @RequestBody AlarmHandleReq req) {
        return ApiResponse.ok("报警已处理", alarmService.handle(id, req, SecurityUtils.currentUsername()));
    }

    @PostMapping("/{id}/ignore")
    public ApiResponse<Alarm> ignore(@PathVariable Long id, @Valid @RequestBody AlarmHandleReq req) {
        return ApiResponse.ok("报警已忽略", alarmService.ignore(id, req, SecurityUtils.currentUsername()));
    }
}