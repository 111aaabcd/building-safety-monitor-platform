package com.example.safety.tcp.handle;

import com.example.safety.aicameraserver.UpdateOperationEnum;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.TowerData;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.mapper.TowerDataMapper;
import com.example.safety.mapper.TowerInfoMapper;
import com.example.safety.mapper.TowerWorkInfoMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务 4-2 塔吊数据处理：
 * 1) 实时数据（properties 含 monitorTime）写 tower_data，并做力矩/风速报警判断与 15 分钟合并；
 * 2) 作业记录（不含 monitorTime）写 tower_work；
 * 3) 配置 tower.ai.baseUrl 后，累计 20 条实时数据调用 AI 风险预测，返回 danger_count>1 报警、warning_count>3 预警。
 * 力矩：>90% 额定力矩预警，>110% 报警；风速：>10.8m/s 预警，>17.2m/s 报警。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TowerDataProcessHandle extends DeviceDataProcessHandle<TowerInfo> {
    private final TowerInfoMapper towerInfoMapper;
    private final TowerDataMapper dataMapper;
    private final TowerWorkInfoMapper workInfoMapper;
    private final MonitorPointAlertMapper monitorPointAlertMapper;
    private final AlertMergeStore mergeStore;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${tower.ai.baseUrl:}")
    private String aiBaseUrl;

    private final Map<String, ArrayList<TowerData>> aiCheckMap = new ConcurrentHashMap<>();

    @EventListener(ApplicationReadyEvent.class)
    @Override
    public void init() {
        dataMap.clear();
        List<TowerInfo> towerInfos = towerInfoMapper.getTowerList();
        for (TowerInfo towerInfo : towerInfos) {
            if (towerInfo.getPlatformEqCode() != null && !towerInfo.getPlatformEqCode().isBlank()) {
                dataMap.put(towerInfo.getPlatformEqCode(), towerInfo);
            }
        }
        log.info("塔吊数据处理句柄初始化完成，加载设备 {} 台", dataMap.size());
    }

    @Override
    public void processData(DeviceReportDTO data) {
        if (data == null || data.getCode() == null) {
            return;
        }
        TowerInfo towerInfo = dataMap.get(data.getCode());
        if (towerInfo == null) {
            log.debug("塔吊上报设备对接码未匹配，忽略：{}", data.getCode());
            return;
        }
        Map<String, Object> properties = data.getProperties();
        if (properties == null || properties.isEmpty()) {
            return;
        }
        if (properties.containsKey("monitorTime")) {
            TowerData towerData = objectMapper.convertValue(properties, TowerData.class);
            towerData.setAssetId(towerInfo.getAssetId());
            if (towerData.getMonitorTime() == null) {
                towerData.setMonitorTime(new Date());
            }
            dataMapper.insert(towerData);
            processMoment(towerInfo, towerData);
            processWind(towerInfo, towerData);
            lstmSafeCheck(towerInfo, towerData);
        } else {
            TowerWorkInfo towerWorkInfo = objectMapper.convertValue(properties, TowerWorkInfo.class);
            towerWorkInfo.setAssetId(towerInfo.getAssetId());
            if (towerWorkInfo.getCreateTime() == null) {
                towerWorkInfo.setCreateTime(new Date());
            }
            workInfoMapper.insert(towerWorkInfo);
        }
    }

    void processMoment(TowerInfo towerInfo, TowerData towerData) {
        Float moment = towerData.getMoment();
        if (moment == null || towerInfo.getRatedMoment() == null) {
            return;
        }
        double rated = towerInfo.getRatedMoment();
        String key = "TOWER_MOMENT:" + towerInfo.getAssetId();
        String warningLog = String.format("力矩预警，当前力矩：%s，额定力矩：%s \r\n", moment, rated);
        String alarmLog = String.format("力矩报警，当前力矩：%s，额定力矩：%s \r\n", moment, rated);
        handleThreshold(towerInfo.getAssetId(), key, "2",
                "力矩预警", "力矩报警", warningLog, alarmLog,
                moment.toString(), moment, rated * 0.9, rated * 1.1);
    }

    void processWind(TowerInfo towerInfo, TowerData towerData) {
        Float windSpeed = towerData.getWindSpeed();
        if (windSpeed == null) {
            return;
        }
        String key = "TOWER_WIND:" + towerInfo.getAssetId();
        String warningLog = String.format("风速预警，当前风速：%s \r\n", windSpeed);
        String alarmLog = String.format("风速报警，当前风速：%s \r\n", windSpeed);
        handleThreshold(towerInfo.getAssetId(), key, "2",
                "风速预警", "风速报警", warningLog, alarmLog,
                windSpeed.toString(), windSpeed, 10.8, 17.2);
    }

    private void handleThreshold(Integer assetId, String storeKey, String monitorAlertType,
                                 String warningContent, String alarmContent,
                                 String warningLog, String alarmLog,
                                 String monitorData, double value, double warningThreshold, double alarmThreshold) {
        boolean warning = value > warningThreshold;
        boolean alarm = value > alarmThreshold;
        Integer existingId = mergeStore.get(storeKey);
        MonitorPointAlert existing = existingId == null ? null : monitorPointAlertMapper.selectById(existingId);
        if (existingId != null && existing == null) {
            mergeStore.remove(storeKey);
        }
        Date now = new Date();
        if (warning) {
            if (existing == null) {
                MonitorPointAlert alert = new MonitorPointAlert()
                        .setEquipmentId(assetId)
                        .setCreateTime(now)
                        .setUpdateTime(now)
                        .setAlertType(alarm ? "1" : "0")
                        .setMonitorAlertType(monitorAlertType)
                        .setContent(alarm ? alarmContent : warningContent)
                        .setMonitorLog(alarm ? alarmLog : warningLog)
                        .setMonitorData(monitorData);
                monitorPointAlertMapper.insert(alert);
                mergeStore.put(storeKey, alert.getId());
            } else {
                if (alarm) {
                    existing.setAlertType("1");
                    existing.setContent(alarmContent);
                }
                String append = alarm ? alarmLog : warningLog;
                existing.setMonitorLog((existing.getMonitorLog() == null ? "" : existing.getMonitorLog()) + append);
                existing.setMonitorData(monitorData);
                existing.setUpdateTime(now);
                monitorPointAlertMapper.updateById(existing);
                mergeStore.put(storeKey, existing.getId());
            }
        } else {
            if (existing != null) {
                existing.setRecoveryData(monitorData);
                existing.setRecoveryTime(now);
                existing.setUpdateTime(now);
                monitorPointAlertMapper.updateById(existing);
            }
            mergeStore.remove(storeKey);
        }
    }

    /**
     * 塔吊 AI 风险预测：每累计超过 20 条实时数据，取最近 20 条调用 tower.ai.baseUrl。
     * 未配置地址时跳过，不伪造 AI 结果；调用失败只记录日志，不影响数据入库与规则报警。
     */
    private void lstmSafeCheck(TowerInfo towerInfo, TowerData towerData) {
        if (aiBaseUrl == null || aiBaseUrl.isBlank()) {
            return;
        }
        String code = towerInfo.getPlatformEqCode();
        if (code == null || code.isBlank()) {
            return;
        }
        ArrayList<TowerData> list = aiCheckMap.computeIfAbsent(code, k -> new ArrayList<>());
        synchronized (list) {
            list.add(towerData);
            if (list.size() <= 20) {
                return;
            }
            list.remove(0);
            try {
                Map<String, Object> requestMap = new HashMap<>();
                requestMap.put("crane_data", new ArrayList<>(list));
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("Accept", MediaType.APPLICATION_JSON_VALUE);
                HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestMap, headers);
                ResponseEntity<String> response = restTemplate.postForEntity(aiBaseUrl, requestEntity, String.class);
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode result = root.path("request_info");
                int dangerCount = result.path("danger_count").asInt(0);
                int warningCount = result.path("warning_count").asInt(0);
                String predict = root.path("last_10_safety_results").toString();
                String momentData = towerData.getMoment() == null ? "" : towerData.getMoment().toString();
                String logText = String.format("AI检测数据异常，当前实时数据：%s \r\n 安全模型预测数据：%s",
                        list, predict);
                if (dangerCount > 1) {
                    saveAiAlert(towerInfo.getAssetId(), "1", "AI检测报警", momentData, logText);
                    log.info("塔吊 AI 检测报警，设备：{}，danger_count={}", code, dangerCount);
                } else if (warningCount > 3) {
                    saveAiAlert(towerInfo.getAssetId(), "0", "AI检测预警", momentData, logText);
                    log.info("塔吊 AI 检测预警，设备：{}，warning_count={}", code, warningCount);
                }
            } catch (Exception ex) {
                log.warn("塔吊 AI 风险预测调用失败（已忽略，不影响塔吊数据存储）：{}", ex.getMessage());
            }
        }
    }

    private void saveAiAlert(Integer assetId, String alertType, String content, String monitorData, String logText) {
        String key = "TOWER_AI:" + assetId;
        Integer existingId = mergeStore.get(key);
        MonitorPointAlert existing = existingId == null ? null : monitorPointAlertMapper.selectById(existingId);
        Date now = new Date();
        if (existing == null) {
            MonitorPointAlert alert = new MonitorPointAlert()
                    .setEquipmentId(assetId)
                    .setCreateTime(now)
                    .setUpdateTime(now)
                    .setAlertType(alertType)
                    .setMonitorAlertType("2")
                    .setContent(content)
                    .setMonitorLog(logText)
                    .setMonitorData(monitorData);
            monitorPointAlertMapper.insert(alert);
            mergeStore.put(key, alert.getId());
        } else {
            if ("1".equals(alertType)) {
                existing.setAlertType("1");
                existing.setContent(content);
            }
            existing.setMonitorLog((existing.getMonitorLog() == null ? "" : existing.getMonitorLog()) + "\r\n" + logText);
            existing.setMonitorData(monitorData);
            existing.setUpdateTime(now);
            monitorPointAlertMapper.updateById(existing);
            mergeStore.put(key, existing.getId());
        }
    }

    /** 设备新增/更新/删除同步入口，供 DeviceService 调用。 */
    public void syncTower(TowerInfo info, String oldCode, UpdateOperationEnum operation) {
        if (operation == UpdateOperationEnum.DELETE) {
            update(null, oldCode, UpdateOperationEnum.DELETE);
            return;
        }
        if (oldCode != null && !oldCode.equals(info.getPlatformEqCode())) {
            update(null, oldCode, UpdateOperationEnum.DELETE);
        }
        update(info, info.getPlatformEqCode(), operation);
    }
}