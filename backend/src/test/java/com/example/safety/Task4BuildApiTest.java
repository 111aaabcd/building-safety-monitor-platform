package com.example.safety;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.safety.dto.DeviceReportDTO;
import com.example.safety.entity.build.ElevatorData;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.TowerData;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.mapper.ElevatorDataMapper;
import com.example.safety.mapper.ElevatorInfoMapper;
import com.example.safety.mapper.MonitorPointAlertMapper;
import com.example.safety.mapper.TowerDataMapper;
import com.example.safety.mapper.TowerInfoMapper;
import com.example.safety.mapper.TowerWorkInfoMapper;
import com.example.safety.tcp.handle.AlertMergeStore;
import com.example.safety.tcp.handle.ElevatorInfoDataProcessHandle;
import com.example.safety.tcp.handle.TowerDataProcessHandle;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务 4 集成测试：塔吊/升降机接口、高支模/深基坑接口、TCP 数据分类存储与报警合并、
 * 设备增删改与 tower_info/elevator_info 联动。
 */
@SpringBootTest(properties = {
        "app.tcp.enabled=false",
        "camera.live.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:safety_task4_test;MODE=MySQL;NON_KEYWORDS=VALUE;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@Transactional
class Task4BuildApiTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TowerInfoMapper towerInfoMapper;
    @Autowired
    private TowerDataMapper towerDataMapper;
    @Autowired
    private TowerWorkInfoMapper towerWorkInfoMapper;
    @Autowired
    private ElevatorInfoMapper elevatorInfoMapper;
    @Autowired
    private ElevatorDataMapper elevatorDataMapper;
    @Autowired
    private MonitorPointAlertMapper monitorPointAlertMapper;
    @Autowired
    private TowerDataProcessHandle towerDataProcessHandle;
    @Autowired
    private ElevatorInfoDataProcessHandle elevatorInfoDataProcessHandle;
    @Autowired
    private AlertMergeStore alertMergeStore;

    private String token;

    @BeforeEach
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        token = body.path("data").path("token").asText();
        assertThat(token).hasSize(44);
    }

    private String auth() {
        return "Bearer " + token;
    }

    @Test
    @DisplayName("任务4-1：塔吊列表/实时数据/工作概览/报警概览/历史分页接口")
    void towerEndpointsWork() throws Exception {
        mockMvc.perform(post("/tower/selectAllTower").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].assetId").value(3))
                .andExpect(jsonPath("$.data[0].platformEqCode").value("DEV-TOWER-001"))
                .andExpect(jsonPath("$.data[0].assetName").value("1#塔吊安全监测仪"))
                .andExpect(jsonPath("$.data[0].locationName").value("塔吊作业区"))
                .andExpect(jsonPath("$.data[0].ratedMoment").value(60.0))
                .andExpect(jsonPath("$.data[0].maxLoad").value(8.0));

        mockMvc.perform(post("/tower/getData/3").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].moment").exists())
                .andExpect(jsonPath("$.data[0].windSpeed").exists());

        mockMvc.perform(post("/tower/getTowerWorkInfo/3").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalTimes").value(2))
                .andExpect(jsonPath("$.data.totalWorkTime").value(35.0))
                .andExpect(jsonPath("$.data.totalLoad").value(7.2))
                .andExpect(jsonPath("$.data.totalEffect").isNumber())
                .andExpect(jsonPath("$.data.totalAlarm").value(0));

        mockMvc.perform(post("/tower/getTowerAlarmInfo/3").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.todayAlarm").value(0))
                .andExpect(jsonPath("$.data.todayWarning").value(0))
                .andExpect(jsonPath("$.data.totalAlarm").value(0))
                .andExpect(jsonPath("$.data.totalWarning").value(0))
                .andExpect(jsonPath("$.data.days30Alarm").isArray())
                .andExpect(jsonPath("$.data.typeList").isArray());

        mockMvc.perform(post("/tower/workList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"3\",\"page\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records.length()").value(2));

        mockMvc.perform(post("/tower/dataList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"3\",\"page\":1,\"pageSize\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.records.length()").value(2));
    }

    @Test
    @DisplayName("任务4-1/4-4：升降机接口与高支模/深基坑列表、监测点、报警统计接口")
    void elevatorAndHfDfpEndpointsWork() throws Exception {
        mockMvc.perform(post("/elevator/selectAllElevator").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].assetId").value(4))
                .andExpect(jsonPath("$.data[0].assetCode").value("DEV-HOIST-001"))
                .andExpect(jsonPath("$.data[0].platformEqCode").value("DEV-HOIST-001"))
                .andExpect(jsonPath("$.data[0].ratedWeight").value(2.0))
                .andExpect(jsonPath("$.data[0].ascendingSpeed").value(1.0))
                .andExpect(jsonPath("$.data[0].ratedLoad").value(10));

        mockMvc.perform(post("/elevator/getData/4").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].xAngle").exists())
                .andExpect(jsonPath("$.data[0].yAngle").exists())
                .andExpect(jsonPath("$.data[0].bias").value(1.17));

        mockMvc.perform(post("/elevator/getElevatorAlarmInfo/4").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.todayAlarm").value(0))
                .andExpect(jsonPath("$.data.todayWarning").value(0))
                .andExpect(jsonPath("$.data.days30").isArray())
                .andExpect(jsonPath("$.data.typeList").isArray());

        mockMvc.perform(post("/elevator/workList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"4\",\"page\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        mockMvc.perform(post("/elevator/dataList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"4\",\"page\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3));

        mockMvc.perform(post("/hfAndDfp/hfList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deviceCode").value("DEV-FORM-001"))
                .andExpect(jsonPath("$.data[0].assetId").value(6))
                .andExpect(jsonPath("$.data[0].assetCode").value("DEV-FORM-001"))
                .andExpect(jsonPath("$.data[0].assetName").exists());

        mockMvc.perform(post("/hfAndDfp/dfpList").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deviceCode").value("DEV-PIT-001"));

        mockMvc.perform(post("/hfAndDfp/monitor/6").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data['高支模沉降监测点']").isArray())
                .andExpect(jsonPath("$.data['高支模沉降监测点'][0].monitorPointName").value("高支模沉降监测点"))
                .andExpect(jsonPath("$.data['高支模沉降监测点'][0].unit").value("mm"));

        mockMvc.perform(post("/hfAndDfp/alarm/6").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.warnCountList").isArray())
                .andExpect(jsonPath("$.data.alarmCountList").isArray())
                .andExpect(jsonPath("$.data.alarmTypeList").isArray());
    }

    @Test
    @DisplayName("任务4-2/4-3：塔吊、升降机 TCP 报文分类存储、阈值报警、报警合并与恢复")
    void tcpDataProcessAndAlertMergeWork() {
        alertMergeStore.clear();
        Date now = new Date();

        // ---------- 塔吊：力矩预警 -> 合并升级为报警 -> 恢复 -> 再次触发为新报警 ----------
        long towerAlertCount = monitorPointAlertMapper.selectCount(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", 3).eq("monitor_alert_type", "2"));
        long towerDataStart = towerDataMapper.selectCount(null);
        Map<String, Object> tp = new HashMap<>();
        tp.put("monitorTime", now);
        tp.put("weight", 2.2);
        tp.put("amplitude", 20.0);
        tp.put("obliguity", 0.5);
        tp.put("windSpeed", 4.0);
        tp.put("moment", 56.0); // 60*0.9=54 < 56 < 66：预警
        tp.put("height", 30.0);
        tp.put("rotation", 45.0);
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        MonitorPointAlert momentAlert = latestAlert(3, "2");
        assertThat(momentAlert).isNotNull();
        assertThat(momentAlert.getAlertType()).isEqualTo("0");
        assertThat(momentAlert.getContent()).isEqualTo("力矩预警");
        assertThat(monitorPointAlertMapper.selectCount(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", 3).eq("monitor_alert_type", "2"))).isEqualTo(towerAlertCount + 1);

        tp.put("moment", 70.0); // >66：合并升级为报警
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        MonitorPointAlert upgraded = monitorPointAlertMapper.selectById(momentAlert.getId());
        assertThat(upgraded.getAlertType()).isEqualTo("1");
        assertThat(upgraded.getContent()).isEqualTo("力矩报警");
        assertThat(upgraded.getMonitorLog()).contains("力矩报警");
        assertThat(monitorPointAlertMapper.selectCount(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", 3).eq("monitor_alert_type", "2"))).isEqualTo(towerAlertCount + 1);

        tp.put("moment", 30.0); // 恢复
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        MonitorPointAlert recovered = monitorPointAlertMapper.selectById(momentAlert.getId());
        assertThat(recovered.getRecoveryData()).isEqualTo("30.0");
        assertThat(recovered.getRecoveryTime()).isNotNull();

        tp.put("moment", 72.0); // 恢复后再次触发：新记录
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        assertThat(monitorPointAlertMapper.selectCount(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", 3).eq("monitor_alert_type", "2"))).isEqualTo(towerAlertCount + 2);

        // 风速：>10.8 预警，>17.2 报警合并
        tp.put("moment", 30.0);
        tp.put("windSpeed", 12.0);
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        MonitorPointAlert windAlert = latestAlert(3, "2");
        assertThat(windAlert.getContent()).isEqualTo("风速预警");
        tp.put("windSpeed", 18.5);
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tp));
        MonitorPointAlert windAlarm = monitorPointAlertMapper.selectById(windAlert.getId());
        assertThat(windAlarm.getAlertType()).isEqualTo("1");
        assertThat(windAlarm.getContent()).isEqualTo("风速报警");

        // 塔吊作业记录入库
        long towerWorkBefore = towerWorkInfoMapper.selectCount(null);
        Map<String, Object> tw = new HashMap<>();
        tw.put("startTime", now);
        tw.put("endTime", now);
        tw.put("liftingPointHeight", 3.0);
        tw.put("liftingPointHeightUnload", 55.0);
        tw.put("liftingPointRadius", 15.0);
        tw.put("liftingPointRadiusUnload", 32.0);
        tw.put("startAngle", 0.0);
        tw.put("endAngle", 90.0);
        tw.put("maxPercent", 60.0);
        tw.put("maxWindSpeed", 4.0);
        tw.put("weight", 3.0);
        tw.put("minRadius", 12.0);
        tw.put("maxRadius", 35.0);
        tw.put("minHeight", 2.0);
        tw.put("maxHeight", 56.0);
        tw.put("maxLoad", 4.0);
        tw.put("remarks", "JUnit塔吊作业");
        towerDataProcessHandle.processData(report("DEV-TOWER-001", tw));
        assertThat(towerWorkInfoMapper.selectCount(null)).isEqualTo(towerWorkBefore + 1);
        TowerWorkInfo savedWork = towerWorkInfoMapper.selectOne(new QueryWrapper<TowerWorkInfo>()
                .eq("remarks", "JUnit塔吊作业").last("LIMIT 1"));
        assertThat(savedWork).isNotNull();
        assertThat(savedWork.getAssetId()).isEqualTo(3);
        // 仅实时数据写入 6 条（4 条力矩 + 2 条风速），作业数据不写 tower_data
        assertThat(towerDataMapper.selectCount(null)).isEqualTo(towerDataStart + 6);

        // ---------- 升降机：超重、超速、角度偏转（xAngle/yAngle 字段正确绑定） ----------
        alertMergeStore.clear();
        Map<String, Object> ep = new HashMap<>();
        ep.put("monitorTime", now);
        ep.put("beforeLock", "0");
        ep.put("afterLock", "0");
        ep.put("xAngle", 0.5);
        ep.put("yAngle", 0.5);
        ep.put("height", 20.0);
        ep.put("speed", 0.5);
        ep.put("weight", 1.9); // 2*0.9=1.8 < 1.9 < 2.2：超重预警
        ep.put("weightPercent", 95.0);
        ep.put("startHeight", 1.5);
        ep.put("endHeight", 20.0);
        ep.put("avgSpeed", 0.5);
        ep.put("liftingDirection", "2");
        ep.put("warningState", "0");
        ep.put("numberOfPeople", 4);
        ep.put("wind", 3.0);
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        MonitorPointAlert weightAlert = latestAlert(4, "3");
        assertThat(weightAlert).isNotNull();
        assertThat(weightAlert.getContent()).isEqualTo("超重预警");
        assertThat(weightAlert.getAlertType()).isEqualTo("0");
        ep.put("weight", 2.3); // >2.2 合并升级
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        MonitorPointAlert weightAlarm = monitorPointAlertMapper.selectById(weightAlert.getId());
        assertThat(weightAlarm.getAlertType()).isEqualTo("1");
        assertThat(weightAlarm.getContent()).isEqualTo("超重报警");

        ep.put("weight", 1.0);
        ep.put("speed", 0.95); // 1*0.9=0.9 < 0.95 < 1.1：超速预警
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        MonitorPointAlert speedAlert = latestAlert(4, "3");
        assertThat(speedAlert.getContent()).isEqualTo("超速预警");
        ep.put("speed", 1.15); // >1.1 合并升级
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        assertThat(monitorPointAlertMapper.selectById(speedAlert.getId()).getContent()).isEqualTo("超速报警");

        ep.put("speed", 0.5);
        ep.put("xAngle", 6.0);
        ep.put("yAngle", 1.0); // >5 预警
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        MonitorPointAlert angleAlert = latestAlert(4, "3");
        assertThat(angleAlert.getContent()).isEqualTo("角度偏差预警");
        assertThat(angleAlert.getAlertType()).isEqualTo("0");
        ep.put("xAngle", 9.0); // >8 合并升级为报警
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        MonitorPointAlert angleAlarm = monitorPointAlertMapper.selectById(angleAlert.getId());
        assertThat(angleAlarm.getAlertType()).isEqualTo("1");
        assertThat(angleAlarm.getContent()).isEqualTo("角度偏差报警");

        // 写入的实时数据应保留 xAngle/yAngle 并计算 bias
        ElevatorData lastData = elevatorDataMapper.selectOne(new QueryWrapper<ElevatorData>()
                .eq("asset_id", 4).orderByDesc("id").last("LIMIT 1"));
        assertThat(lastData.getXAngle()).isEqualTo(9.0);
        assertThat(lastData.getYAngle()).isEqualTo(1.0);
        assertThat(lastData.getBias()).isEqualTo(Math.round(Math.sqrt(82.0) * 100.0) / 100.0);

        ep.put("xAngle", 1.0);
        ep.put("yAngle", 0.5); // 恢复
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ep));
        assertThat(monitorPointAlertMapper.selectById(angleAlert.getId()).getRecoveryTime()).isNotNull();

        // 升降机作业记录（含 startTime 时写 elevator_work，不写 elevator_data）
        long elevWorkBefore = elevatorWorkInfoMapperCount();
        long elevDataBefore = elevatorDataMapper.selectCount(null);
        Map<String, Object> ew = new HashMap<>();
        ew.put("startTime", now);
        ew.put("endTime", now);
        ew.put("weight", 1.0);
        ew.put("numberOfPeople", 3);
        ew.put("startFloor", 1);
        ew.put("endFloor", 6);
        ew.put("wind", 2.8);
        ew.put("speed", 0.7);
        ew.put("angle", 1.0);
        ew.put("angleY", 0.3);
        ew.put("startHeight", 1.5);
        ew.put("endHeight", 18.0);
        ew.put("height", 16.5);
        ew.put("direction", "2");
        ew.put("remarks", "JUnit升降机作业");
        elevatorInfoDataProcessHandle.processData(report("DEV-HOIST-001", ew));
        assertThat(elevatorWorkInfoMapperCount()).isEqualTo(elevWorkBefore + 1);
        assertThat(elevatorDataMapper.selectCount(null)).isEqualTo(elevDataBefore);
    }

    @Autowired
    private com.example.safety.mapper.ElevatorWorkInfoMapper elevatorWorkInfoMapper;

    private long elevatorWorkInfoMapperCount() {
        return elevatorWorkInfoMapper.selectCount(null);
    }

    @Test
    @DisplayName("任务4-1/4-2/4-3：设备新增/修改/删除联动塔吊与升降机基础信息及处理器映射")
    void deviceCrudSyncsBuildInfo() throws Exception {
        String towerBody = "{\"deviceCode\":\"DEV-T4-UTOWER\",\"deviceName\":\"单测塔吊\",\"locationId\":4,\"typeId\":3,"
                + "\"model\":\"UT-1\",\"remark\":\"junit\","
                + "\"extraParams\":{\"ratedMoment\":\"80\",\"ratedLoad\":\"5\",\"maxLoad\":\"7\",\"maxHeight\":\"110\"}}";
        MvcResult createTower = mockMvc.perform(post("/api/devices").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(towerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extraParams.ratedMoment").value("80.0"))
                .andReturn();
        long tid = objectMapper.readTree(createTower.getResponse().getContentAsByteArray())
                .path("data").path("id").asLong();
        assertThat(tid).isPositive();
        TowerInfo towerInfo = towerInfoMapper.selectOne(new QueryWrapper<TowerInfo>().eq("asset_id", (int) tid));
        assertThat(towerInfo).isNotNull();
        assertThat(towerInfo.getRatedMoment()).isEqualTo(80.0);
        assertThat(towerInfo.getRatedLoad()).isEqualTo(5.0);
        assertThat(towerDataProcessHandle.contains("DEV-T4-UTOWER")).isTrue();

        String towerUpdate = "{\"deviceCode\":\"DEV-T4-UTOWER\",\"deviceName\":\"单测塔吊改\",\"locationId\":4,\"typeId\":3,"
                + "\"model\":\"UT-1\",\"remark\":\"junit\",\"extraParams\":{\"ratedMoment\":\"100\"}}";
        mockMvc.perform(put("/api/devices/" + tid).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(towerUpdate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extraParams.ratedMoment").value("100.0"));
        TowerInfo updatedTower = towerInfoMapper.selectOne(new QueryWrapper<TowerInfo>().eq("asset_id", (int) tid));
        assertThat(updatedTower.getRatedMoment()).isEqualTo(100.0);
        assertThat(updatedTower.getRatedLoad()).isEqualTo(5.0);

        mockMvc.perform(delete("/api/devices/" + tid).header("Authorization", auth()))
                .andExpect(status().isOk());
        assertThat(towerInfoMapper.selectCount(new QueryWrapper<TowerInfo>().eq("asset_id", (int) tid))).isZero();
        assertThat(towerDataProcessHandle.contains("DEV-T4-UTOWER")).isFalse();

        String elevatorBody = "{\"deviceCode\":\"DEV-T4-UHOIST\",\"deviceName\":\"单测升降机\",\"locationId\":2,\"typeId\":4,"
                + "\"model\":\"UH-1\",\"remark\":\"junit\","
                + "\"extraParams\":{\"ratedWeight\":\"3.0\",\"ascendingSpeed\":\"1.2\",\"ratedLoad\":\"12\"}}";
        MvcResult createElevator = mockMvc.perform(post("/api/devices").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(elevatorBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extraParams.ratedWeight").value("3.0"))
                .andReturn();
        long eid = objectMapper.readTree(createElevator.getResponse().getContentAsByteArray())
                .path("data").path("id").asLong();
        ElevatorInfo elevatorInfo = elevatorInfoMapper.selectOne(new QueryWrapper<ElevatorInfo>().eq("asset_id", (int) eid));
        assertThat(elevatorInfo).isNotNull();
        assertThat(elevatorInfo.getRatedWeight()).isEqualTo(3.0);
        assertThat(elevatorInfo.getAscendingSpeed()).isEqualTo(1.2);
        assertThat(elevatorInfoDataProcessHandle.contains("DEV-T4-UHOIST")).isTrue();

        String elevatorUpdate = "{\"deviceCode\":\"DEV-T4-UHOIST\",\"deviceName\":\"单测升降机改\",\"locationId\":2,\"typeId\":4,"
                + "\"model\":\"UH-1\",\"remark\":\"junit\",\"extraParams\":{\"ratedWeight\":\"4.0\"}}";
        mockMvc.perform(put("/api/devices/" + eid).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(elevatorUpdate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extraParams.ratedWeight").value("4.0"));
        ElevatorInfo updatedElevator = elevatorInfoMapper.selectOne(new QueryWrapper<ElevatorInfo>().eq("asset_id", (int) eid));
        assertThat(updatedElevator.getRatedWeight()).isEqualTo(4.0);
        assertThat(updatedElevator.getAscendingSpeed()).isEqualTo(1.2);

        mockMvc.perform(delete("/api/devices/" + eid).header("Authorization", auth()))
                .andExpect(status().isOk());
        assertThat(elevatorInfoMapper.selectCount(new QueryWrapper<ElevatorInfo>().eq("asset_id", (int) eid))).isZero();
        assertThat(elevatorInfoDataProcessHandle.contains("DEV-T4-UHOIST")).isFalse();
    }

    private DeviceReportDTO report(String code, Map<String, Object> properties) {
        DeviceReportDTO dto = new DeviceReportDTO();
        dto.setId("junit-sim");
        dto.setCode(code);
        dto.setProperties(properties);
        return dto;
    }

    private MonitorPointAlert latestAlert(int equipmentId, String monitorAlertType) {
        List<MonitorPointAlert> list = monitorPointAlertMapper.selectList(new QueryWrapper<MonitorPointAlert>()
                .eq("equipment_id", equipmentId)
                .eq("monitor_alert_type", monitorAlertType)
                .orderByDesc("id"));
        return list.isEmpty() ? null : list.get(0);
    }
}