package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.common.PageResult;
import com.example.safety.dto.CameraReq;
import com.example.safety.entity.Camera;
import com.example.safety.entity.VideoProcessTask;
import com.example.safety.service.CameraService;
import com.example.safety.service.VideoProcessingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cameras")
@RequiredArgsConstructor
public class CameraController {
    private final CameraService cameraService;
    private final VideoProcessingService videoProcessingService;

    @GetMapping
    public ApiResponse<PageResult<Camera>> page(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(cameraService.pageCameras(keyword, status, page, size));
    }

    @GetMapping("/all")
    public ApiResponse<List<Camera>> all() {
        return ApiResponse.ok(cameraService.listAll());
    }

    @GetMapping("/environment")
    public ApiResponse<Map<String, Object>> environment() {
        return ApiResponse.ok(videoProcessingService.environment());
    }

    @GetMapping("/{id}")
    public ApiResponse<Camera> detail(@PathVariable Long id) {
        return ApiResponse.ok(cameraService.getDetail(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Camera> create(@Valid @RequestBody CameraReq req) {
        return ApiResponse.ok("新增摄像头成功", cameraService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Camera> update(@PathVariable Long id, @Valid @RequestBody CameraReq req) {
        return ApiResponse.ok("修改摄像头成功", cameraService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SAFETY')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        cameraService.delete(id);
        return ApiResponse.ok("删除摄像头成功", null);
    }

    @PostMapping("/{id}/snapshot")
    public ApiResponse<VideoProcessTask> snapshot(@PathVariable Long id) {
        VideoProcessTask task = videoProcessingService.captureSnapshot(id);
        return ApiResponse.ok(task.getMessage(), task);
    }

    @PostMapping("/{id}/ai-analyze")
    public ApiResponse<VideoProcessTask> aiAnalyze(@PathVariable Long id) {
        VideoProcessTask task = videoProcessingService.analyzeCamera(id);
        return ApiResponse.ok(task.getMessage(), task);
    }

    @GetMapping("/{id}/tasks")
    public ApiResponse<PageResult<VideoProcessTask>> tasks(@PathVariable Long id,
                                                           @RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(videoProcessingService.pageTasks(id, page, size));
    }
}