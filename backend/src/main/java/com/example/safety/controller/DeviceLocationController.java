package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.dto.DeviceLocationReq;
import com.example.safety.dto.TreeNode;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.service.DeviceLocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class DeviceLocationController {
    private final DeviceLocationService locationService;

    @GetMapping("/tree")
    public ApiResponse<List<TreeNode>> tree() {
        return ApiResponse.ok(locationService.tree());
    }

    @GetMapping
    public ApiResponse<List<DeviceLocation>> list() {
        return ApiResponse.ok(locationService.listOrdered());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<DeviceLocation> create(@Valid @RequestBody DeviceLocationReq req) {
        return ApiResponse.ok("新增区域成功", locationService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<DeviceLocation> update(@PathVariable Long id, @Valid @RequestBody DeviceLocationReq req) {
        return ApiResponse.ok("修改区域成功", locationService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        locationService.delete(id);
        return ApiResponse.ok("删除区域成功", null);
    }
}