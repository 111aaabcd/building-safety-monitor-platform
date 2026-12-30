package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.dto.MonitorPointReq;
import com.example.safety.entity.MonitorPoint;
import com.example.safety.service.MonitorPointService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/monitor-points")
@RequiredArgsConstructor
public class MonitorPointController {
    private final MonitorPointService pointService;

    @GetMapping
    public ApiResponse<List<MonitorPoint>> list(@RequestParam(required = false) Long deviceId) {
        return ApiResponse.ok(pointService.listByDevice(deviceId));
    }

    @GetMapping("/{id}")
    public ApiResponse<MonitorPoint> detail(@PathVariable Long id) {
        return ApiResponse.ok(pointService.getDetail(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<MonitorPoint> create(@Valid @RequestBody MonitorPointReq req) {
        return ApiResponse.ok("新增监测点成功", pointService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<MonitorPoint> update(@PathVariable Long id, @Valid @RequestBody MonitorPointReq req) {
        return ApiResponse.ok("修改监测点成功", pointService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        pointService.delete(id);
        return ApiResponse.ok("删除监测点成功", null);
    }
}