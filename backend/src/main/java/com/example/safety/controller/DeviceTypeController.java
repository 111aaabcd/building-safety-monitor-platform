package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.dto.DeviceTypeReq;
import com.example.safety.dto.TreeNode;
import com.example.safety.entity.DeviceType;
import com.example.safety.service.DeviceTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/device-types")
@RequiredArgsConstructor
public class DeviceTypeController {
    private final DeviceTypeService typeService;

    @GetMapping("/tree")
    public ApiResponse<List<TreeNode>> tree() {
        return ApiResponse.ok(typeService.tree());
    }

    @GetMapping
    public ApiResponse<List<DeviceType>> list() {
        return ApiResponse.ok(typeService.listOrdered());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<DeviceType> create(@Valid @RequestBody DeviceTypeReq req) {
        return ApiResponse.ok("新增设备类型成功", typeService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<DeviceType> update(@PathVariable Long id, @Valid @RequestBody DeviceTypeReq req) {
        return ApiResponse.ok("修改设备类型成功", typeService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        typeService.delete(id);
        return ApiResponse.ok("删除设备类型成功", null);
    }
}