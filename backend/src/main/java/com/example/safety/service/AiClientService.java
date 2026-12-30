package com.example.safety.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 识别服务对接层。
 * 配置 app.ai.base-url 后，会把图片地址 POST 到 {base-url}/predict；
 * 未配置时返回明确标注为 MOCK_RULE 的演示结果，不冒充真实模型输出。
 */
@Service
@RequiredArgsConstructor
public class AiClientService {
    private final ObjectMapper objectMapper;

    @Value("${app.ai.base-url:}")
    private String baseUrl;
    @Value("${app.ai.timeout-seconds:5}")
    private int timeoutSeconds;
    @Value("${app.ai.mock-when-unconfigured:true}")
    private boolean mockWhenUnconfigured;

    public Map<String, Object> analyze(String cameraCode, String imageUrl) {
        if (baseUrl != null && !baseUrl.isBlank()) {
            try {
                return callRemote(cameraCode, imageUrl);
            } catch (Exception ex) {
                if (!mockWhenUnconfigured) {
                    Map<String, Object> error = new LinkedHashMap<>();
                    error.put("mode", "REMOTE_ERROR");
                    error.put("summary", "AI 服务调用失败：" + ex.getMessage());
                    error.put("detections", List.of());
                    return error;
                }
                Map<String, Object> fallback = buildMockResult(cameraCode, imageUrl);
                fallback.put("note", "远程 AI 服务不可用，已回退到演示规则结果：" + ex.getMessage());
                return fallback;
            }
        }
        return buildMockResult(cameraCode, imageUrl);
    }

    private Map<String, Object> callRemote(String cameraCode, String imageUrl) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("cameraCode", cameraCode);
        body.put("imageUrl", imageUrl);
        String json = objectMapper.writeValueAsString(body);
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl.replaceAll("/$", "") + "/predict"))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = objectMapper.readValue(response.body(), Map.class);
        parsed.put("mode", "REMOTE_AI");
        return parsed;
    }

    private Map<String, Object> buildMockResult(String cameraCode, String imageUrl) {
        int hash = Math.abs((cameraCode == null ? "CAM" : cameraCode).hashCode());
        boolean helmetOk = hash % 3 != 0;
        boolean vestOk = hash % 4 != 0;
        List<Map<String, Object>> detections = new ArrayList<>();
        detections.add(detection("person", "作业人员", 0.86 + (hash % 8) / 100.0, 1));
        detections.add(detection("helmet", helmetOk ? "已佩戴安全帽" : "未佩戴安全帽", helmetOk ? 0.93 : 0.78, 1));
        detections.add(detection("vest", vestOk ? "已穿反光背心" : "未穿反光背心", vestOk ? 0.91 : 0.74, 1));
        detections.add(detection("fire_smoke", "未发现烟火", 0.97, 0));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mode", "MOCK_RULE");
        result.put("model", "unconfigured-rule-demo");
        result.put("cameraCode", cameraCode);
        result.put("imageUrl", imageUrl);
        result.put("summary", !helmetOk ? "发现未佩戴安全帽人员，请现场复核" : "演示检测：人员着装基本合规");
        result.put("detections", detections);
        result.put("note", "未配置 app.ai.base-url，当前为演示规则结果，不是真实 AI 识别。");
        return result;
    }

    private Map<String, Object> detection(String type, String label, double confidence, int count) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("label", label);
        item.put("confidence", Math.round(confidence * 100) / 100.0);
        item.put("count", count);
        return item;
    }
}