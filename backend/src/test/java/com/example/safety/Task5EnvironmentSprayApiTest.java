package com.example.safety;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.entity.environment.EnvironmentValue;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.mapper.EnvironmentMonitorPointMapper;
import com.example.safety.mapper.EnvironmentValueMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.mapper.SpraySystemMapper;
import com.example.safety.mapper.SprayTaskMapper;
import com.example.safety.scheduledtasks.EnvironmentDataTask;
import com.example.safety.scheduledtasks.SprayTaskScheduler;
import com.example.safety.tcp.SpraySystemDataProcessService;
import com.example.safety.tcp.handle.AlertMergeStore;
import com.example.safety.tcp.handle.EnvironmentDataProcessHandle;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务 5 集成测试：环境监测点列表/更新、环境信息综合查询、环境监测值分页、
 * 环境 TCP 数据处理与报警合并/恢复、每小时/每日周期统计与 30 天清理、
 * 喷淋记录与喷淋任务配置接口、喷淋任务下次执行时间滚动计算。
 */
@SpringBootTest(properties = {
        "app.tcp.enabled=false",
        "camera.live.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:safety_task5_test;MODE=MySQL;NON_KEYWORDS=VALUE;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@Transactional
class Task5EnvironmentSprayApiTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EnvironmentMonitorPointMapper environmentMonitorPointMapper;
    @Autowired
    private EnvironmentValueMapper environmentValueMapper;
    @Autowired
    private MonitorPointAlertMapper monitorPointAlertMapper;
    @Autowired
    private SpraySystemMapper spraySystemMapper;
    @Autowired
    private SprayTaskMapper sprayTaskMapper;
    @Autowired
    private EnvironmentDataProcessHandle environmentDataProcessHandle;
    @Autowired
    private EnvironmentDataTask environmentDataTask;
    @Autowired
    private AlertMergeStore alertMergeStore;
    @Autowired
    private SpraySystemDataProcessService spraySystemDataProcessService;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        alertMergeStore.clear();
        spraySystemDataProcessService.resetStates();
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        token = body.path("data").path("token").asText();
        assertThat(token).isNotBlank();
    }

    @AfterEach
    void cleanMemoryState() {
        alertMergeStore.remove("ENV:pm25");
        spraySystemDataProcessService.resetStates();
    }

    private String auth() {
        return "Bearer " + token;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode bodyOf(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    @Test
    @DisplayName("任务5-1：环境监测点列表固定7项，按ID更新阈值/喷淋配置，非法参数校验")
    void monitorPointListAndUpdateWork() throws Exception {
        MvcResult listResult = mockMvc.perform(post("/api/environmentMonitorPoint/list").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(7))
                .andReturn();
        JsonNode points = bodyOf(listResult).path("data");
        Map<String, JsonNode> byCode = new HashMap<>();
        for (JsonNode point : points) {
            byCode.put(point.path("pointCode").asText(), point);
        }
        assertThat(byCode.keySet()).containsExactlyInAnyOrder("temp", "humidity", "wind", "noise", "tsp", "pm10", "pm25");
        JsonNode pm25 = byCode.get("pm25");
        assertThat(pm25.path("pointName").asText()).isEqualTo("1#楼PM2.5监测点");
        assertThat(pm25.path("unit").asText()).isEqualTo("μg/m³");
        assertThat(pm25.path("warnUpper").asDouble()).isEqualTo(75.0);
        assertThat(pm25.path("alarmUpper").asDouble()).isEqualTo(115.0);
        assertThat(pm25.path("isSpraySystem").asText()).isEqualTo("1");
        assertThat(pm25.path("startSprayValue").asDouble()).isEqualTo(75.0);
        assertThat(pm25.path("closeSprayValue").asDouble()).isEqualTo(35.0);

        // 用 tsp 点测试更新，避免 refresh 修改 pm25 内存阈值影响 TCP 报警测试
        JsonNode tsp = byCode.get("tsp");
        int tspId = tsp.path("id").asInt();
        Map<String, Object> update = new LinkedHashMap<>();
        update.put("id", tspId);
        update.put("pointName", "1#楼TSP监测点-调整");
        update.put("warnUpper", 95);
        update.put("alarmUpper", 140);
        update.put("unit", "μg/m³");
        update.put("isSpraySystem", "1");
        update.put("startSprayValue", 95);
        update.put("closeSprayValue", 40);
        mockMvc.perform(post("/api/environmentMonitorPoint/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        EnvironmentMonitorPoint updated = environmentMonitorPointMapper.selectById(tspId);
        assertThat(updated.getPointName()).isEqualTo("1#楼TSP监测点-调整");
        assertThat(updated.getWarnUpper()).isEqualByComparingTo("95");
        assertThat(updated.getAlarmUpper()).isEqualByComparingTo("140");
        assertThat(updated.getStartSprayValue()).isEqualTo(95.0);
        assertThat(updated.getCloseSprayValue()).isEqualTo(40.0);
        assertThat(updated.getPointCode()).isEqualTo("tsp");
        assertThat(updated.getUpdateUserId()).isEqualTo(1L);
        assertThat(updated.getUpdateTime()).isNotNull();

        MvcResult after = mockMvc.perform(post("/api/environmentMonitorPoint/list").header("Authorization", auth()))
                .andExpect(status().isOk()).andReturn();
        JsonNode updatedNode = null;
        for (JsonNode point : bodyOf(after).path("data")) {
            if (point.path("id").asInt() == tspId) {
                updatedNode = point;
            }
        }
        assertThat(updatedNode).isNotNull();
        assertThat(updatedNode.path("updateUserName").asText()).isEqualTo("系统管理员");
        assertThat(updatedNode.path("updateTime").asText()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");

        // 下限大于上限 -> 400
        Map<String, Object> invalid = new LinkedHashMap<>();
        invalid.put("id", tspId);
        invalid.put("warnLower", 100);
        invalid.put("warnUpper", 50);
        mockMvc.perform(post("/api/environmentMonitorPoint/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        // 喷淋开关非法 -> 400
        Map<String, Object> invalidSpray = new LinkedHashMap<>();
        invalidSpray.put("id", tspId);
        invalidSpray.put("isSpraySystem", "9");
        mockMvc.perform(post("/api/environmentMonitorPoint/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(invalidSpray)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        // 缺少ID -> 400
        mockMvc.perform(post("/api/environmentMonitorPoint/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pointName\":\"无ID\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        // 不存在的ID -> 404
        mockMvc.perform(post("/api/environmentMonitorPoint/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":99999,\"warnUpper\":10}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("任务5-1：环境信息综合查询返回实时/24小时/近一周/空气质量分析/喷淋记录，监测值分页支持条件筛选")
    void environmentInfoAndPagingWork() throws Exception {
        mockMvc.perform(post("/api/environmentValue/getEnvironmentInfo").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.realTimeList.length()").value(7))
                .andExpect(jsonPath("$.data.pm25List.length()").value(24))
                .andExpect(jsonPath("$.data.pm10List.length()").value(24))
                .andExpect(jsonPath("$.data.noiseList.length()").value(24))
                .andExpect(jsonPath("$.data.temperatureList.length()").value(7))
                .andExpect(jsonPath("$.data.pm25AvgList.length()").value(7))
                .andExpect(jsonPath("$.data.spraySystem.length()").value(2))
                .andExpect(jsonPath("$.data.airQuality").isArray());

        MvcResult info = mockMvc.perform(post("/api/environmentValue/getEnvironmentInfo").header("Authorization", auth()))
                .andExpect(status().isOk()).andReturn();
        JsonNode data = bodyOf(info).path("data");
        JsonNode rtPm25 = null;
        for (JsonNode item : data.path("realTimeList")) {
            if ("pm25".equals(item.path("monitorPointCode").asText())) {
                rtPm25 = item;
            }
        }
        assertThat(rtPm25).isNotNull();
        assertThat(rtPm25.path("value").asDouble()).isEqualTo(38.0);
        assertThat(rtPm25.path("pointName").asText()).isEqualTo("1#楼PM2.5监测点");
        assertThat(rtPm25.path("unit").asText()).isEqualTo("μg/m³");
        assertThat(rtPm25.path("assetName").asText()).isEqualTo("1#楼环境监测仪");

        // 空气质量分级统计：28优、42/55/68良、88轻度、120中度、180重度
        Map<String, Integer> quality = new LinkedHashMap<>();
        int total = 0;
        for (JsonNode row : data.path("airQuality")) {
            quality.put(row.path("level").asText(), row.path("count").asInt());
            total += row.path("count").asInt();
        }
        assertThat(total).isEqualTo(7);
        assertThat(quality.get("优")).isEqualTo(1);
        assertThat(quality.get("良")).isEqualTo(3);
        assertThat(quality.get("轻度污染")).isEqualTo(1);
        assertThat(quality.get("中度污染")).isEqualTo(1);
        assertThat(quality.get("重度污染")).isEqualTo(1);

        // 趋势数据按时间升序
        JsonNode pm25Hour = data.path("pm25List");
        assertThat(pm25Hour.get(0).path("monitorTime").asText())
                .isLessThan(pm25Hour.get(23).path("monitorTime").asText());
        assertThat(pm25Hour.get(0).path("maxValue").asDouble()).isGreaterThan(pm25Hour.get(0).path("minValue").asDouble());
        JsonNode temps = data.path("temperatureList");
        assertThat(temps.get(0).path("maxValue").asDouble()).isGreaterThan(temps.get(0).path("minValue").asDouble());

        // 分页：实时数据
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateType\":\"real_time\",\"pageNum\":1,\"pageSize\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(7))
                .andExpect(jsonPath("$.data.records.length()").value(3))
                .andExpect(jsonPath("$.data.current").value(1))
                .andExpect(jsonPath("$.data.size").value(3));

        // 分页：PM2.5 日统计
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateType\":\"day_time\",\"monitorPointCode\":\"pm25\",\"pageNum\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(7))
                .andExpect(jsonPath("$.data.records.length()").value(7))
                .andExpect(jsonPath("$.data.records[0].monitorPointCode").value("pm25"))
                .andExpect(jsonPath("$.data.records[0].dateType").value("day_time"))
                .andExpect(jsonPath("$.data.records[0].pointName").value("1#楼PM2.5监测点"))
                .andExpect(jsonPath("$.data.records[0].unit").value("μg/m³"))
                .andExpect(jsonPath("$.data.records[0].assetName").value("1#楼环境监测仪"))
                .andExpect(jsonPath("$.data.records[0].avgValue").value(180.0));

        // 监测点名称模糊查询
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"monitorPointName\":\"PM2.5\",\"dateType\":\"day_time\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(7));

        // 分页：PM10 小时统计第二页
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"monitorPointCode\":\"pm10\",\"dateType\":\"hour_time\",\"pageNum\":2,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(24))
                .andExpect(jsonPath("$.data.records.length()").value(10));

        // 时间范围过滤：温度日统计昨天和前天共 2 条
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        Map<String, Object> range = new LinkedHashMap<>();
        range.put("monitorPointCode", "temp");
        range.put("dateType", "day_time");
        range.put("startTime", sdf.format(toDate(dayStart.minusDays(2))));
        range.put("endTime", sdf.format(toDate(dayStart.minusDays(1))));
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(range)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        // 不存在的监测点
        mockMvc.perform(post("/api/environmentValue/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"monitorPointCode\":\"not_exist\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.records.length()").value(0));
    }

    @Test
    @DisplayName("任务5-2：环境TCP数据处理入库、阈值预警升级报警并合并同一记录、恢复正常写恢复数据，离线喷淋记录异常")
    void environmentTcpDataProcessAndAlarmMergeWork() throws Exception {
        EnvironmentMonitorPoint pm25Point = environmentMonitorPointMapper.selectOne(
                new LambdaQueryWrapper<EnvironmentMonitorPoint>().eq(EnvironmentMonitorPoint::getPointCode, "pm25"));
        assertThat(pm25Point).isNotNull();
        long beforeCount = environmentValueMapper.selectCount(null);

        // 1) 预警：PM2.5=80（>75 且 <=115）；humidity 别名 hum=65 入库；非数字/未知属性忽略
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("pm25", "80");
        props.put("temp", 24.8);
        props.put("hum", "65");
        props.put("noise", "not-a-number");
        props.put("unknown_key", "123");
        environmentDataProcessHandle.processData(report("env-report-1", "DEV-ENV-001", props));

        assertThat(environmentValueMapper.selectCount(null)).isEqualTo(beforeCount + 3);
        EnvironmentValue latestPm25 = latestRealTime("pm25");
        assertThat(latestPm25.getValue()).isEqualTo(80.0);
        assertThat(latestPm25.getAssetId()).isEqualTo(1);
        assertThat(latestPm25.getDateType()).isEqualTo("real_time");
        assertThat(latestPm25.getMonitorTime()).isNotNull();
        EnvironmentValue latestHum = latestRealTime("humidity");
        assertThat(latestHum.getValue()).isEqualTo(65.0);
        EnvironmentValue latestTemp = latestRealTime("temp");
        assertThat(latestTemp.getValue()).isEqualTo(24.8);

        List<MonitorPointAlert> alerts = envAlerts(pm25Point.getId());
        assertThat(alerts).hasSize(1);
        MonitorPointAlert alert = alerts.get(0);
        assertThat(alert.getAlertType()).isEqualTo("0");
        assertThat(alert.getMonitorAlertType()).isEqualTo("4");
        assertThat(alert.getEquipmentId()).isEqualTo(1);
        assertThat(alert.getMonitorPointId()).isEqualTo(pm25Point.getId());
        assertThat(alert.getContent()).contains("预警");
        assertThat(alert.getMonitorData()).isEqualTo("80.0");
        assertThat(alert.getMonitorLog()).contains("超上限预警");
        assertThat(alert.getRecoveryTime()).isNull();

        // 2) 超过报警上限 115：复用同一条报警，预警升级为报警
        environmentDataProcessHandle.processData(report("env-report-2", "DEV-ENV-001", Map.of("pm25", "120")));
        alerts = envAlerts(pm25Point.getId());
        assertThat(alerts).hasSize(1);
        alert = alerts.get(0);
        assertThat(alert.getAlertType()).isEqualTo("1");
        assertThat(alert.getContent()).contains("报警");
        assertThat(alert.getMonitorData()).isEqualTo("120.0");
        assertThat(alert.getMonitorLog()).contains("超上限报警");
        assertThat(alert.getMonitorLog().split("环境预警", -1).length - 1).isEqualTo(1);
        assertThat(alert.getMonitorLog().split("环境报警", -1).length - 1).isEqualTo(1);

        // 3) 15 分钟内继续超标：仍合并为同一条，日志追加
        environmentDataProcessHandle.processData(report("env-report-3", "DEV-ENV-001", Map.of("pm25", "130")));
        alerts = envAlerts(pm25Point.getId());
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).getMonitorData()).isEqualTo("130.0");
        assertThat(alerts.get(0).getMonitorLog().split("环境报警", -1).length - 1).isEqualTo(2);

        // 4) 恢复正常：写 recoveryData/recoveryTime，合并缓存移除
        environmentDataProcessHandle.processData(report("env-report-4", "DEV-ENV-001", Map.of("pm25", "30")));
        alerts = envAlerts(pm25Point.getId());
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).getRecoveryData()).isEqualTo("30.0");
        assertThat(alerts.get(0).getRecoveryTime()).isNotNull();
        assertThat(alertMergeStore.get("ENV:pm25")).isNull();

        // 5) 恢复正常后再次超标：创建新报警记录
        environmentDataProcessHandle.processData(report("env-report-5", "DEV-ENV-001", Map.of("pm25", "81")));
        assertThat(envAlerts(pm25Point.getId())).hasSize(2);

        // 6) 监测点触发喷淋联动：PM2.5>75 触发开启、<35 触发关闭；种子喷淋设备离线，记录操作异常（operationType=2）
        List<SpraySystem> triggerRecords = spraySystemMapper.selectList(new LambdaQueryWrapper<SpraySystem>()
                .eq(SpraySystem::getTriggerType, "1")
                .eq(SpraySystem::getEquipmentId, 10)
                .ge(SpraySystem::getOperationTime, new Date(System.currentTimeMillis() - 10 * 60 * 1000)));
        assertThat(triggerRecords).isNotEmpty();
        SpraySystem record = triggerRecords.get(triggerRecords.size() - 1);
        assertThat(record.getMonitorPointId()).isEqualTo(pm25Point.getId());
        assertThat(record.getLocationId()).isEqualTo(2);
        assertThat(record.getOperationReason()).contains("设备离线");
        assertThat(record.getOperationType()).isEqualTo("2");
    }

    @Test
    @DisplayName("任务5-2：每小时/每日统计计算最大最小平均值且幂等，日任务清理30天前实时数据并保留统计数据")
    void environmentPeriodicStatisticsAndCleanupWork() throws Exception {
        LocalDateTime nowHour = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        LocalDateTime hourBoundary = nowHour.plusHours(1);

        int hourCount = environmentDataTask.aggregateHour(hourBoundary);
        assertThat(hourCount).isEqualTo(7);
        EnvironmentValue pm25Hour = environmentValueMapper.selectOne(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, "pm25")
                .eq(EnvironmentValue::getDateType, "hour_time")
                .eq(EnvironmentValue::getMonitorTime, toDate(hourBoundary)));
        assertThat(pm25Hour).isNotNull();
        assertThat(pm25Hour.getValue()).isEqualTo(38.0);
        assertThat(pm25Hour.getAvgValue()).isEqualTo(38.0);
        assertThat(pm25Hour.getMaxValue()).isEqualTo(38.0);
        assertThat(pm25Hour.getMinValue()).isEqualTo(38.0);
        assertThat(pm25Hour.getAssetId()).isEqualTo(1);
        // 幂等：重复执行同一统计时间点不产生重复记录
        assertThat(environmentDataTask.aggregateHour(hourBoundary)).isEqualTo(7);
        assertThat(environmentValueMapper.selectCount(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, "pm25")
                .eq(EnvironmentValue::getDateType, "hour_time")
                .eq(EnvironmentValue::getMonitorTime, toDate(hourBoundary)))).isEqualTo(1);

        // 插入一条 40 天前的实时数据，验证每日任务统计后清理
        EnvironmentValue oldValue = new EnvironmentValue()
                .setMonitorPointCode("pm25")
                .setAssetId(1)
                .setValue(50.0)
                .setMonitorTime(toDate(LocalDateTime.now().minusDays(40)))
                .setDateType("real_time");
        environmentValueMapper.insert(oldValue);

        LocalDateTime dayBoundary = LocalDate.now().atStartOfDay().plusDays(1);
        int[] dayResult = environmentDataTask.aggregateDayAndClean(dayBoundary);
        assertThat(dayResult[0]).isEqualTo(7);
        assertThat(dayResult[1]).isGreaterThanOrEqualTo(1);
        assertThat(environmentValueMapper.selectById(oldValue.getId())).isNull();

        EnvironmentValue pm25Day = environmentValueMapper.selectOne(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, "pm25")
                .eq(EnvironmentValue::getDateType, "day_time")
                .eq(EnvironmentValue::getMonitorTime, toDate(dayBoundary)));
        assertThat(pm25Day).isNotNull();
        // 当天只有种子实时值 38.0（40 天前的数据不在 [dayBoundary-1d, dayBoundary) 区间）
        assertThat(pm25Day.getAvgValue()).isEqualTo(38.0);
        assertThat(pm25Day.getMaxValue()).isEqualTo(38.0);
        assertThat(pm25Day.getMinValue()).isEqualTo(38.0);
        // 重复执行幂等
        assertThat(environmentDataTask.aggregateDayAndClean(dayBoundary)[0]).isEqualTo(7);
        assertThat(environmentValueMapper.selectCount(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, "pm25")
                .eq(EnvironmentValue::getDateType, "day_time")
                .eq(EnvironmentValue::getMonitorTime, toDate(dayBoundary)))).isEqualTo(1);

        // 统计数据（hour_time/day_time）不被清理
        long statCount = environmentValueMapper.selectCount(new LambdaQueryWrapper<EnvironmentValue>()
                .in(EnvironmentValue::getDateType, "hour_time", "day_time"));
        assertThat(statCount).isGreaterThan(0);
        assertThat(environmentDataTask.cleanupRealTimeBefore(toDate(LocalDateTime.now().minusDays(30)))).isZero();
    }

    @Test
    @DisplayName("任务5-3：喷淋记录分页/条件筛选，喷淋任务配置分页/新增/修改/删除及参数校验")
    void spraySystemAndTaskCrudWork() throws Exception {
        // 喷淋记录
        MvcResult listResult = mockMvc.perform(post("/api/spraySystem/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pageNum\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records.length()").value(2))
                .andReturn();
        JsonNode records = bodyOf(listResult).path("data").path("records");
        assertThat(records.get(0).path("triggerType").asText()).isEqualTo("2");
        assertThat(records.get(0).path("operationType").asText()).isEqualTo("0");
        assertThat(records.get(0).path("assetName").asText()).isEqualTo("1#楼自动喷淋设备");
        assertThat(records.get(0).path("assetLocation").asText()).isEqualTo("1#住宅楼施工区");
        assertThat(records.get(1).path("triggerType").asText()).isEqualTo("1");
        assertThat(records.get(1).path("operationType").asText()).isEqualTo("1");
        assertThat(records.get(1).path("pointName").asText()).isEqualTo("1#楼PM2.5监测点");

        mockMvc.perform(post("/api/spraySystem/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetName\":\"喷淋\",\"locationName\":\"1#住宅楼\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
        mockMvc.perform(post("/api/spraySystem/list").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"operationType\":\"2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        // 喷淋任务列表：种子 1 条禁用任务
        mockMvc.perform(post("/api/spraySystem/taskList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pageNum\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].taskName").value("1#楼每日降尘喷淋"))
                .andExpect(jsonPath("$.data.records[0].isEnable").value("0"))
                .andExpect(jsonPath("$.data.records[0].cycleUnit").value("DAYS"))
                .andExpect(jsonPath("$.data.records[0].locationName").value("1#住宅楼施工区"));

        // 新增任务（禁用状态，避免调度线程在测试事务中执行）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        String startText = sdf.format(new Date(System.currentTimeMillis() + 60 * 60 * 1000));
        Map<String, Object> create = new LinkedHashMap<>();
        create.put("taskName", "JUnit喷淋任务");
        create.put("startTime", startText);
        create.put("duration", 5);
        create.put("cycle", 1);
        create.put("cycleUnit", "days");
        create.put("locationId", 2);
        create.put("isEnable", "0");
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(create)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(post("/api/spraySystem/taskList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"taskName\":\"JUnit喷淋\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].taskName").value("JUnit喷淋任务"))
                .andExpect(jsonPath("$.data.records[0].cycleUnit").value("DAYS"))
                .andExpect(jsonPath("$.data.records[0].nextTime").value(startText))
                .andExpect(jsonPath("$.data.records[0].locationName").value("1#住宅楼施工区"));
        SprayTask created = sprayTaskMapper.selectOne(new LambdaQueryWrapper<SprayTask>()
                .eq(SprayTask::getTaskName, "JUnit喷淋任务"));
        assertThat(created).isNotNull();
        assertThat(created.getNextTime()).isEqualTo(created.getStartTime());
        assertThat(created.getDuration()).isEqualTo(5);
        assertThat(created.getCreateTime()).isNotNull();

        // 修改任务
        Map<String, Object> modify = new LinkedHashMap<>();
        modify.put("id", created.getId());
        modify.put("taskName", "JUnit喷淋任务-修改");
        modify.put("duration", 15);
        modify.put("isEnable", "0");
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(modify)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
        SprayTask modified = sprayTaskMapper.selectById(created.getId());
        assertThat(modified.getTaskName()).isEqualTo("JUnit喷淋任务-修改");
        assertThat(modified.getDuration()).isEqualTo(15);
        assertThat(modified.getStartTime()).isEqualTo(created.getStartTime());
        assertThat(modified.getNextTime()).isEqualTo(created.getNextTime());

        // 参数校验：时长为 0、周期单位非法、位置不存在、启停状态非法、ID 不存在
        Map<String, Object> badDuration = new LinkedHashMap<>(create);
        badDuration.put("taskName", "非法时长");
        badDuration.put("duration", 0);
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(badDuration)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        Map<String, Object> badUnit = new LinkedHashMap<>(create);
        badUnit.put("taskName", "非法单位");
        badUnit.put("cycleUnit", "SECONDS");
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(badUnit)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        Map<String, Object> badLocation = new LinkedHashMap<>(create);
        badLocation.put("taskName", "非法位置");
        badLocation.put("locationId", 99999);
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(badLocation)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        Map<String, Object> badEnable = new LinkedHashMap<>(create);
        badEnable.put("taskName", "非法状态");
        badEnable.put("isEnable", "2");
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(json(badEnable)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        mockMvc.perform(post("/api/spraySystem/update").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":99999,\"taskName\":\"不存在\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));

        // 删除任务
        mockMvc.perform(post("/api/spraySystem/delete").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":" + created.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
        assertThat(sprayTaskMapper.selectById(created.getId())).isNull();
        mockMvc.perform(post("/api/spraySystem/delete").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":" + created.getId() + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(post("/api/spraySystem/delete").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("任务5-4：喷淋任务下次执行时间按分钟/小时/天/周/月滚动计算")
    void schedulerCalculateNextExecutionTimeWorks() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 28, 8, 0, 0);
        Date startDate = toDate(start);

        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.minusMinutes(5)), 10, "MINUTES")))
                .isEqualTo(start);
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start), 10, "MINUTES")))
                .isEqualTo(start.plusMinutes(10));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusMinutes(5)), 10, "MINUTES")))
                .isEqualTo(start.plusMinutes(10));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusMinutes(15)), 10, "MINUTES")))
                .isEqualTo(start.plusMinutes(20));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusMinutes(30)), 2, "HOURS")))
                .isEqualTo(start.plusHours(2));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusHours(3)), 2, "HOURS")))
                .isEqualTo(start.plusHours(4));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusHours(1)), 1, "DAYS")))
                .isEqualTo(start.plusDays(1));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusDays(10)), 1, "WEEKS")))
                .isEqualTo(start.plusDays(14));
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(startDate, toDate(start.plusDays(2)), 1, "WEEKS")))
                .isEqualTo(start.plusDays(7));
        LocalDateTime jan31 = LocalDateTime.of(2026, 1, 31, 8, 0, 0);
        // Calendar 逐月滚动：1月31日 -> 2月28日 -> 3月28日（与模板 Calendar 逻辑一致）
        assertThat(toLocal(SprayTaskScheduler.calculateNextExecutionTime(toDate(jan31), toDate(LocalDateTime.of(2026, 3, 1, 0, 0)), 1, "MONTHS")))
                .isEqualTo(LocalDateTime.of(2026, 3, 28, 8, 0, 0));

        assertThatThrownBy(() -> SprayTaskScheduler.calculateNextExecutionTime(startDate, new Date(), 1, "SECONDS"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SprayTaskScheduler.calculateNextExecutionTime(startDate, new Date(), 0, "MINUTES"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private DeviceReportDTO report(String id, String code, Map<String, Object> properties) {
        DeviceReportDTO dto = new DeviceReportDTO();
        dto.setId(id);
        dto.setCode(code);
        dto.setProperties(properties);
        return dto;
    }

    private EnvironmentValue latestRealTime(String pointCode) {
        return environmentValueMapper.selectOne(new LambdaQueryWrapper<EnvironmentValue>()
                .eq(EnvironmentValue::getMonitorPointCode, pointCode)
                .eq(EnvironmentValue::getDateType, "real_time")
                .orderByDesc(EnvironmentValue::getId)
                .last("LIMIT 1"));
    }

    private List<MonitorPointAlert> envAlerts(Integer monitorPointId) {
        return monitorPointAlertMapper.selectList(new LambdaQueryWrapper<MonitorPointAlert>()
                .eq(MonitorPointAlert::getMonitorAlertType, "4")
                .eq(MonitorPointAlert::getMonitorPointId, monitorPointId)
                .orderByAsc(MonitorPointAlert::getId));
    }

    private Date toDate(LocalDateTime time) {
        return Date.from(time.atZone(ZoneId.systemDefault()).toInstant());
    }

    private LocalDateTime toLocal(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }
}