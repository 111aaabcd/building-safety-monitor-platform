package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.common.PageResult;
import com.example.safety.dto.DeviceReq;
import com.example.safety.entity.Device;
import com.example.safety.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {
    private final DeviceService deviceService;

    @GetMapping
    public ApiResponse<PageResult<Device>> page(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Long locationId,
                                                @RequestParam(required = false) Long typeId,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(deviceService.pageDevices(keyword, locationId, typeId, status, page, size));
    }

    @GetMapping("/all")
    public ApiResponse<List<Device>> all() {
        return ApiResponse.ok(deviceService.listAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Device> detail(@PathVariable Long id) {
        return ApiResponse.ok(deviceService.getDetail(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Device> create(@Valid @RequestBody DeviceReq req) {
        return ApiResponse.ok("新增设备成功", deviceService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Device> update(@PathVariable Long id, @Valid @RequestBody DeviceReq req) {
        return ApiResponse.ok("修改设备成功", deviceService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return ApiResponse.ok("删除设备成功", null);
    }

    @PostMapping("/{id}/online")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Device> markOnline(@PathVariable Long id) {
        Device device = deviceService.getDetail(id);
        return ApiResponse.ok("设备已标记上线", deviceService.markOnline(device.getDeviceCode(), "MANUAL", "手动标记上线"));
    }

    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Device> markOffline(@PathVariable Long id) {
        return ApiResponse.ok("设备已标记离线", deviceService.markOffline(id, "MANUAL", "手动标记离线"));
    }
}