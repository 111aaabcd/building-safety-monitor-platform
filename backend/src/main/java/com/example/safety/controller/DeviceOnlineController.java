package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.common.PageResult;
import com.example.safety.entity.DeviceOnlineRecord;
import com.example.safety.service.DeviceOnlineService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/device-online-records")
@RequiredArgsConstructor
public class DeviceOnlineController {
    private final DeviceOnlineService onlineService;

    @GetMapping
    public ApiResponse<PageResult<DeviceOnlineRecord>> page(@RequestParam(required = false) Long deviceId,
                                                            @RequestParam(required = false) String deviceCode,
                                                            @RequestParam(required = false) String eventType,
                                                            @RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(onlineService.pageRecords(deviceId, deviceCode, eventType, page, size));
    }
}