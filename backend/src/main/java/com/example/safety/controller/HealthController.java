package com.example.safety.controller;

import com.example.safety.common.ApiResponse;
import com.example.safety.security.TokenService;
import com.example.safety.service.VideoProcessingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {
    private final TokenService tokenService;
    private final VideoProcessingService videoProcessingService;

    @Value("${spring.profiles.active:demo}")
    private String profile;
    @Value("${app.tcp.port:9099}")
    private int tcpPort;

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("profile", profile);
        data.put("tokenStore", tokenService.storeBackend());
        data.put("tcpPort", tcpPort);
        data.put("video", videoProcessingService.environment());
        return ApiResponse.ok(data);
    }
}