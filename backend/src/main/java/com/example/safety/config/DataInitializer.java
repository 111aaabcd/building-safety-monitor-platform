package com.example.safety.config;

import com.example.safety.dto.MonitorDataReq;
import com.example.safety.entity.*;
import com.example.safety.entity.build.*;
import com.example.safety.entity.environment.*;
import com.example.safety.mapper.*;
import com.example.safety.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final AdminUserService adminUserService;
    private final DeviceLocationService locationService;
    private final DeviceTypeService typeService;
    private final DeviceService deviceService;
    private final MonitorPointService pointService;
    private final MonitorDataService monitorDataService;
    private final DeviceOnlineService onlineService;
    private final CameraService cameraService;
    private final com.example.safety.camera.service.CameraService taskCameraService;
    private final PasswordEncoder passwordEncoder;
    private final TowerInfoMapper towerInfoMapper;
    private final TowerDataMapper towerDataMapper;
    private final TowerWorkInfoMapper towerWorkInfoMapper;
    private final ElevatorInfoMapper elevatorInfoMapper;
    private final ElevatorDataMapper elevatorDataMapper;
    private final ElevatorWorkInfoMapper elevatorWorkInfoMapper;
    private final EnvironmentMonitorPointMapper environmentMonitorPointMapper;
    private final EnvironmentValueMapper environmentValueMapper;
    private final SprayTaskMapper sprayTaskMapper;
    private final SpraySystemMapper spraySystemMapper;

    @Override
    public void run(String... args) {
        seedUsers();
        if (locationService.count() == 0) {
            seedLocationsAndTypes();
        }
        if (deviceService.count() == 0 && locationService.count() >= 5 && typeService.count() >= 8) {
            seedDevicesPointsAndCameras();
        }
        seedBuildEquipment();
        seedEnvironmentAndSpray();
        log.info("DataInitializer finished: users={}, locations={}, types={}, devices={}, points={}, cameras={}, taskCameras={}, towers={}, elevators={}, envPoints={}, envValues={}, sprayTasks={}, sprayRecords={}",
                adminUserService.count(), locationService.count(), typeService.count(),
                deviceService.count(), pointService.count(), cameraService.count(), taskCameraService.count(),
                towerInfoMapper.selectCount(null), elevatorInfoMapper.selectCount(null),
                environmentMonitorPointMapper.selectCount(null), environmentValueMapper.selectCount(null),
                sprayTaskMapper.selectCount(null), spraySystemMapper.selectCount(null));
    }

    private void seedUsers() {
        if (adminUserService.count() > 0) {
            return;
        }
        createUser("admin", "admin123", "系统管理员", "ADMIN", "13800000001");
        createUser("safety", "123456", "安全员张工", "SAFETY", "13800000002");
        createUser("manager", "123456", "项目经理李工", "MANAGER", "13800000003");
        log.info("Seeded admin_user: admin/admin123, safety/123456, manager/123456");
    }

    private void createUser(String username, String rawPassword, String realName, String role, String phone) {
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRealName(realName);
        user.setRole(role);
        user.setPhone(phone);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        adminUserService.save(user);
    }

    private void seedLocationsAndTypes() {
        DeviceLocation root = location("智慧工地示范区", 0L, "LOC-ROOT", "山东省德州市实训演示工地", 1);
        DeviceLocation b1 = location("1#住宅楼施工区", root.getId(), "LOC-B1", "1#楼及周边作业面", 1);
        DeviceLocation b2 = location("2#住宅楼施工区", root.getId(), "LOC-B2", "2#楼及周边作业面", 2);
        DeviceLocation crane = location("塔吊作业区", root.getId(), "LOC-CRANE", "1#塔吊覆盖范围", 3);
        location("材料堆场与出入口", root.getId(), "LOC-GATE", "南门、材料堆场", 4);

        DeviceType sensor = type("监测传感器", 0L, "TYPE-SENSOR", "sensor", "工地物联网监测设备", 1);
        type("环境监测仪", sensor.getId(), "TYPE-ENV", "cloud", "扬尘、噪声、温湿度", 1);
        type("塔吊监测仪", sensor.getId(), "TYPE-TOWER", "crane", "起重量、风速、吊钩高度", 2);
        type("升降机监测仪", sensor.getId(), "TYPE-HOIST", "lift", "载重、运行状态", 3);
        type("深基坑监测仪", sensor.getId(), "TYPE-PIT", "pit", "基坑水平位移", 4);
        type("高支模监测仪", sensor.getId(), "TYPE-FORMWORK", "formwork", "支架沉降", 5);
        DeviceType video = type("视频监控设备", 0L, "TYPE-VIDEO", "video", "摄像头与视频处理", 2);
        type("AI 摄像头", video.getId(), "TYPE-CAMERA", "camera", "支持抓拍与图像分析", 1);
        // 任务 5：喷淋设备类型（追加在末尾，保持原有类型 ID 不变）
        type("喷淋设备", 0L, "TYPE-SPRINKLER", "spray", "自动喷淋控制", 3);
    }

    private DeviceLocation location(String name, Long parentId, String code, String address, int sort) {
        DeviceLocation entity = new DeviceLocation();
        entity.setName(name);
        entity.setParentId(parentId);
        entity.setLocationCode(code);
        entity.setAddress(address);
        entity.setSortNo(sort);
        entity.setStatus(1);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        locationService.save(entity);
        return entity;
    }

    private DeviceType type(String name, Long parentId, String code, String icon, String desc, int sort) {
        DeviceType entity = new DeviceType();
        entity.setName(name);
        entity.setParentId(parentId);
        entity.setTypeCode(code);
        entity.setIcon(icon);
        entity.setDescription(desc);
        entity.setSortNo(sort);
        entity.setStatus(1);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        typeService.save(entity);
        return entity;
    }

    private void seedDevicesPointsAndCameras() {
        Device env1 = device("DEV-ENV-001", "1#楼环境监测仪", 2L, 2L, "ENV-100", "192.168.10.11", "ONLINE");
        Device env2 = device("DEV-ENV-002", "2#楼环境监测仪", 3L, 2L, "ENV-100", "192.168.10.12", "OFFLINE");
        Device tower = device("DEV-TOWER-001", "1#塔吊安全监测仪", 4L, 3L, "TC-200", "192.168.10.21", "ONLINE");
        Device hoist = device("DEV-HOIST-001", "1#施工升降机监测仪", 2L, 4L, "SC-100", "192.168.10.31", "OFFLINE");
        Device pit = device("DEV-PIT-001", "深基坑位移监测仪", 2L, 5L, "PIT-50", "192.168.10.41", "ONLINE");
        Device form = device("DEV-FORM-001", "高支模沉降监测仪", 3L, 6L, "FM-20", "192.168.10.51", "OFFLINE");
        Device camDev1 = device("DEV-CAM-001", "南门AI摄像头", 5L, 8L, "CAM-4K", "192.168.10.61", "ONLINE");
        Device camDev2 = device("DEV-CAM-002", "塔吊全景摄像头", 4L, 8L, "CAM-4K", "192.168.10.62", "OFFLINE");
        Device camDev3 = device("DEV-CAM-003", "1#楼作业面摄像头", 2L, 8L, "CAM-4K", "192.168.10.63", "ONLINE");
        // 任务 5-4：1#楼施工区自动喷淋设备（与环境监测仪 DEV-ENV-001 同位置，供监测点/定时任务联动）
        device("DEV-SPRINKLER-001", "1#楼自动喷淋设备", 2L, 9L, "SPR-100", "192.168.10.71", "OFFLINE");

        MonitorPoint pm10 = point("PT-ENV-PM10", "1#楼PM10监测点", env1.getId(), "PM10", "颗粒物PM10", "μg/m³", "0", "80", "HIGH");
        point("PT-ENV-NOISE", "1#楼噪声监测点", env1.getId(), "NOISE", "噪声", "dB", "30", "70", "MEDIUM");
        point("PT-ENV-TEMP", "1#楼温度监测点", env1.getId(), "TEMPERATURE", "温度", "℃", "-5", "40", "LOW");
        point("PT-ENV-HUM", "1#楼湿度监测点", env1.getId(), "HUMIDITY", "湿度", "%RH", "20", "90", "LOW");
        point("PT-ENV2-PM10", "2#楼PM10监测点", env2.getId(), "PM10", "颗粒物PM10", "μg/m³", "0", "80", "HIGH");
        MonitorPoint towerLoad = point("PT-TOWER-LOAD", "塔吊起重量监测点", tower.getId(), "LOAD", "起重量", "t", "0", "6", "CRITICAL");
        MonitorPoint towerWind = point("PT-TOWER-WIND", "塔吊风速监测点", tower.getId(), "WIND_SPEED", "风速", "m/s", "0", "12", "HIGH");
        point("PT-TOWER-HEIGHT", "塔吊吊钩高度监测点", tower.getId(), "HEIGHT", "吊钩高度", "m", "0", "110", "MEDIUM");
        point("PT-HOIST-LOAD", "升降机载重监测点", hoist.getId(), "HOIST_LOAD", "升降机载重", "t", "0", "2", "HIGH");
        MonitorPoint pitDisplace = point("PT-PIT-DISPLACE", "基坑水平位移监测点", pit.getId(), "PIT_DISPLACEMENT", "基坑水平位移", "mm", "0", "30", "HIGH");
        MonitorPoint formSettle = point("PT-FORM-SETTLE", "高支模沉降监测点", form.getId(), "FORMWORK_SETTLEMENT", "支架沉降", "mm", "0", "20", "HIGH");

        camera("CAM-001", "南门AI摄像头", 5L, camDev1.getId(), "rtsp://127.0.0.1:8554/live/cam1", "RTSP", "ONLINE");
        camera("CAM-002", "塔吊全景摄像头", 4L, camDev2.getId(), "rtmp://127.0.0.1:1935/live/cam2", "RTMP", "OFFLINE");
        camera("CAM-003", "1#楼作业面摄像头", 2L, camDev3.getId(), "rtmp://127.0.0.1:1935/live/cam3", "RTMP", "ONLINE");

        // 任务 3-1 摄像头表 device_camera 种子数据（asset_id 对应设备表 device.id）
        taskCamera(camDev1.getId(), "1", "1", "http://127.0.0.1:8068/hls/cam1/index.m3u8", "1,2,3,6", 1, "南门主出入口 AI 监控");
        taskCamera(camDev2.getId(), "0", "1", "http://127.0.0.1:8068/hls/cam2/index.m3u8", "1,2", 2, "塔吊吊装作业全景监控");
        taskCamera(camDev3.getId(), "1", "1", "http://127.0.0.1:8068/hls/cam3/index.m3u8", "1,3,6", 3, "1#楼作业面安全监控");

        // 初始上下线记录与正常演示数据
        onlineService.record(env1, "ONLINE", "SYSTEM", "系统初始化：演示设备在线");
        onlineService.record(tower, "ONLINE", "SYSTEM", "系统初始化：演示设备在线");
        onlineService.record(pit, "ONLINE", "SYSTEM", "系统初始化：演示设备在线");
        onlineService.record(camDev1, "ONLINE", "SYSTEM", "系统初始化：演示设备在线");
        ingestSeed(env1.getDeviceCode(), pm10.getId(), new BigDecimal("36.5"));
        ingestSeed(tower.getDeviceCode(), towerLoad.getId(), new BigDecimal("2.35"));
        ingestSeed(tower.getDeviceCode(), towerWind.getId(), new BigDecimal("3.80"));
        ingestSeed(pit.getDeviceCode(), pitDisplace.getId(), new BigDecimal("8.20"));
        ingestSeed(form.getDeviceCode(), formSettle.getId(), new BigDecimal("6.50"));
    }

    private Device device(String code, String name, Long locationId, Long typeId, String model, String ip, String status) {
        Device entity = new Device();
        entity.setDeviceCode(code);
        entity.setDeviceName(name);
        entity.setLocationId(locationId);
        entity.setTypeId(typeId);
        entity.setModel(model);
        entity.setIpAddress(ip);
        entity.setStatus(status);
        entity.setInstallTime(LocalDateTime.now().minusDays(30));
        entity.setLastOnlineTime("ONLINE".equals(status) ? LocalDateTime.now().minusMinutes(2) : null);
        entity.setRemark("系统初始化演示设备");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        deviceService.save(entity);
        return entity;
    }

    private MonitorPoint point(String code, String name, Long deviceId, String metricCode, String metricName,
                               String unit, String min, String max, String level) {
        MonitorPoint entity = new MonitorPoint();
        entity.setPointCode(code);
        entity.setPointName(name);
        entity.setDeviceId(deviceId);
        entity.setMetricCode(metricCode);
        entity.setMetricName(metricName);
        entity.setUnit(unit);
        entity.setThresholdMin(new BigDecimal(min));
        entity.setThresholdMax(new BigDecimal(max));
        entity.setAlarmLevel(level);
        entity.setEnabled(1);
        entity.setRemark("系统初始化监测点");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        pointService.save(entity);
        return entity;
    }

    private void camera(String code, String name, Long locationId, Long deviceId, String streamUrl,
                        String protocol, String status) {
        Camera entity = new Camera();
        entity.setCameraCode(code);
        entity.setCameraName(name);
        entity.setLocationId(locationId);
        entity.setDeviceId(deviceId);
        entity.setStreamUrl(streamUrl);
        entity.setProtocol(protocol);
        entity.setStatus(status);
        entity.setAiEnabled(1);
        entity.setRemark("系统初始化演示摄像头");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        cameraService.save(entity);
    }

    private void taskCamera(Long assetId, String status, String isEnable, String wvpOpenUrl,
                            String aiMonitorType, int sort, String remark) {
        com.example.safety.entity.camera.Camera entity = new com.example.safety.entity.camera.Camera();
        entity.setAssetId(assetId)
                .setStatus(status)
                .setIsEnable(isEnable)
                .setWvpOpenUrl(wvpOpenUrl)
                .setAiMonitorType(aiMonitorType)
                .setSort(sort)
                .setRemark(remark);
        taskCameraService.save(entity);
    }

    /** 任务 4-1：为已有种子塔吊/升降机设备补齐基础信息、实时数据、作业记录（只在空表时写入）。 */
    private void seedBuildEquipment() {
        Device towerDevice = deviceService.getByCode("DEV-TOWER-001");
        if (towerDevice != null && towerInfoMapper.selectCount(null) == 0) {
            int assetId = towerDevice.getId().intValue();
            towerInfoMapper.insert(new TowerInfo()
                    .setAssetId(assetId)
                    .setForwardArmLength(50.0)
                    .setBackwardArmLength(15.0)
                    .setMaxHeight(100.0)
                    .setRatedLoad(6.0)
                    .setMaxLoad(8.0)
                    .setRatedMoment(60.0));
            LocalDateTime now = LocalDateTime.now();
            towerDataMapper.insert(new TowerData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(30)))
                    .setWeight(2.35f).setAmplitude(22.0f).setObliguity(0.6f).setWindSpeed(3.8f)
                    .setMoment(51.7f).setHeight(30.0f).setRotation(45.0f));
            towerDataMapper.insert(new TowerData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(20)))
                    .setWeight(2.1f).setAmplitude(24.0f).setObliguity(0.8f).setWindSpeed(4.2f)
                    .setMoment(50.4f).setHeight(45.0f).setRotation(90.0f));
            towerDataMapper.insert(new TowerData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(10)))
                    .setWeight(2.4f).setAmplitude(21.0f).setObliguity(0.5f).setWindSpeed(3.6f)
                    .setMoment(50.4f).setHeight(38.0f).setRotation(120.0f));

            LocalDateTime today = LocalDate.now().atStartOfDay();
            towerWorkInfoMapper.insert(new TowerWorkInfo()
                    .setAssetId(assetId)
                    .setStartTime(toDate(today.plusMinutes(1))).setEndTime(toDate(today.plusMinutes(21)))
                    .setCreateTime(toDate(today.plusMinutes(21)))
                    .setLiftingPointHeight(5.0f).setLiftingPointHeightUnload(55.0f)
                    .setLiftingPointRadius(18.0f).setLiftingPointRadiusUnload(36.0f)
                    .setStartAngle(0.0).setEndAngle(90.0).setMaxPercent(65.0).setMaxWindSpeed(4.0)
                    .setWeight(3.2).setMinRadius(15.0).setMaxRadius(38.0)
                    .setMinHeight(4.0).setMaxHeight(58.0).setMaxLoad(4.5)
                    .setRemarks("系统初始化演示作业记录：1#塔吊吊装"));
            towerWorkInfoMapper.insert(new TowerWorkInfo()
                    .setAssetId(assetId)
                    .setStartTime(toDate(today.plusMinutes(30))).setEndTime(toDate(today.plusMinutes(45)))
                    .setCreateTime(toDate(today.plusMinutes(45)))
                    .setLiftingPointHeight(2.0f).setLiftingPointHeightUnload(70.0f)
                    .setLiftingPointRadius(20.0f).setLiftingPointRadiusUnload(42.0f)
                    .setStartAngle(30.0).setEndAngle(150.0).setMaxPercent(72.0).setMaxWindSpeed(4.5)
                    .setWeight(4.0).setMinRadius(18.0).setMaxRadius(44.0)
                    .setMinHeight(2.0).setMaxHeight(72.0).setMaxLoad(5.2)
                    .setRemarks("系统初始化演示作业记录：高层材料倒运"));
        }

        Device hoistDevice = deviceService.getByCode("DEV-HOIST-001");
        if (hoistDevice != null && elevatorInfoMapper.selectCount(null) == 0) {
            int assetId = hoistDevice.getId().intValue();
            elevatorInfoMapper.insert(new ElevatorInfo()
                    .setAssetId(assetId)
                    .setRatedWeight(2.0)
                    .setBasicHeight(1.5)
                    .setAscendingSpeed(1.0)
                    .setRatedLoad(10)
                    .setCabinSize(1.5)
                    .setMaxAscendingHeight(100.0));
            LocalDateTime now = LocalDateTime.now();
            elevatorDataMapper.insert(new ElevatorData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(30)))
                    .setBeforeLock("0").setAfterLock("0").setXAngle(1.2).setYAngle(0.8)
                    .setHeight(12.0).setSpeed(0.6).setWeight(1.1).setWeightPercent(55.0)
                    .setStartHeight(1.5).setEndHeight(12.0).setAvgSpeed(0.6)
                    .setLiftingDirection("1").setWarningState("0").setNumberOfPeople(4).setWind(3.2));
            elevatorDataMapper.insert(new ElevatorData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(20)))
                    .setBeforeLock("0").setAfterLock("0").setXAngle(1.5).setYAngle(1.0)
                    .setHeight(24.0).setSpeed(0.7).setWeight(1.2).setWeightPercent(60.0)
                    .setStartHeight(1.5).setEndHeight(24.0).setAvgSpeed(0.65)
                    .setLiftingDirection("1").setWarningState("0").setNumberOfPeople(5).setWind(3.0));
            elevatorDataMapper.insert(new ElevatorData().setAssetId(assetId).setMonitorTime(toDate(now.minusMinutes(10)))
                    .setBeforeLock("0").setAfterLock("0").setXAngle(1.0).setYAngle(0.6)
                    .setHeight(30.0).setSpeed(0.65).setWeight(1.0).setWeightPercent(50.0)
                    .setStartHeight(1.5).setEndHeight(30.0).setAvgSpeed(0.62)
                    .setLiftingDirection("1").setWarningState("0").setNumberOfPeople(3).setWind(3.1));

            LocalDateTime today = LocalDate.now().atStartOfDay();
            elevatorWorkInfoMapper.insert(new ElevatorWorkInfo()
                    .setAssetId(assetId)
                    .setStartTime(toDate(today.plusMinutes(5))).setEndTime(toDate(today.plusMinutes(15)))
                    .setCreateTime(toDate(today.plusMinutes(15)))
                    .setWeight(1.0).setNumberOfPeople(4).setStartFloor(1).setEndFloor(8)
                    .setWind(3.0).setSpeed(0.8).setAngle(1.0).setAngleY(0.4)
                    .setStartHeight(1.5).setEndHeight(25.0).setHeight(23.5).setDirection("2")
                    .setRemarks("系统初始化演示升降机作业记录"));
            elevatorWorkInfoMapper.insert(new ElevatorWorkInfo()
                    .setAssetId(assetId)
                    .setStartTime(toDate(today.plusMinutes(25))).setEndTime(toDate(today.plusMinutes(40)))
                    .setCreateTime(toDate(today.plusMinutes(40)))
                    .setWeight(1.2).setNumberOfPeople(6).setStartFloor(1).setEndFloor(12)
                    .setWind(3.1).setSpeed(0.85).setAngle(1.2).setAngleY(0.6)
                    .setStartHeight(1.5).setEndHeight(38.0).setHeight(36.5).setDirection("2")
                    .setRemarks("系统初始化演示升降机作业记录"));
        }
    }

    /** 任务 5：环境监测点、环境监测值（实时/每小时/每日演示数据）、喷淋任务与喷淋记录（仅在对应表为空时写入）。 */
    private void seedEnvironmentAndSpray() {
        Device envDevice = deviceService.getByCode("DEV-ENV-001");
        Device sprinkler = deviceService.getByCode("DEV-SPRINKLER-001");
        String envDeviceCode = envDevice == null ? "DEV-ENV-001" : envDevice.getDeviceCode();
        int envAssetId = envDevice == null || envDevice.getId() == null ? 1 : envDevice.getId().intValue();
        int sprinklerId = sprinkler == null || sprinkler.getId() == null ? 10 : sprinkler.getId().intValue();

        if (environmentMonitorPointMapper.selectCount(null) == 0) {
            // 参数顺序：报警下限、报警上限、预警下限、预警上限
            envPoint("temp", "1#楼温度监测点", envDeviceCode, "℃", 0.0, 40.0, 5.0, 35.0, null, null, null);
            envPoint("humidity", "1#楼湿度监测点", envDeviceCode, "%RH", 20.0, 90.0, 30.0, 85.0, null, null, null);
            envPoint("wind", "1#楼风速监测点", envDeviceCode, "m/s", null, 10.8, null, 8.0, null, null, null);
            envPoint("noise", "1#楼噪声监测点", envDeviceCode, "dB", null, 70.0, null, 65.0, null, null, null);
            envPoint("tsp", "1#楼TSP监测点", envDeviceCode, "μg/m³", null, 150.0, null, 100.0, null, null, null);
            envPoint("pm10", "1#楼PM10监测点", envDeviceCode, "μg/m³", null, 150.0, null, 100.0, null, null, null);
            // PM2.5 监测点启用喷淋联动：>75 开启喷淋，<35 关闭喷淋
            envPoint("pm25", "1#楼PM2.5监测点", envDeviceCode, "μg/m³", null, 115.0, null, 75.0, "1", 75.0, 35.0);
            log.info("Seeded environment_monitor_point: 7 fixed points");
        }

        if (environmentValueMapper.selectCount(null) == 0) {
            LocalDateTime now = LocalDateTime.now();
            Date realTime = toDate(now.minusMinutes(2));
            envValue("temp", envAssetId, 24.5, realTime, "real_time", null, null, null);
            envValue("humidity", envAssetId, 62.0, realTime, "real_time", null, null, null);
            envValue("wind", envAssetId, 3.2, realTime, "real_time", null, null, null);
            envValue("noise", envAssetId, 58.0, realTime, "real_time", null, null, null);
            envValue("tsp", envAssetId, 90.0, realTime, "real_time", null, null, null);
            envValue("pm10", envAssetId, 52.0, realTime, "real_time", null, null, null);
            envValue("pm25", envAssetId, 38.0, realTime, "real_time", null, null, null);

            // 最近 24 个整点的小时统计（pm25、pm10、noise）
            LocalDateTime hourStart = now.truncatedTo(ChronoUnit.HOURS);
            for (int i = 23; i >= 0; i--) {
                LocalDateTime hour = hourStart.minusHours(i);
                Date monitorTime = toDate(hour);
                double pm25 = 35.0 + (i % 8) * 4.0;          // 35 ~ 63
                envValue("pm25", envAssetId, pm25, monitorTime, "hour_time", pm25 + 6.0, Math.max(1.0, pm25 - 6.0), pm25);
                double pm10 = 55.0 + (i % 6) * 6.0;          // 55 ~ 85
                envValue("pm10", envAssetId, pm10, monitorTime, "hour_time", pm10 + 10.0, pm10 - 8.0, pm10);
                double noise = 52.0 + (i % 5) * 3.0;         // 52 ~ 64
                envValue("noise", envAssetId, noise, monitorTime, "hour_time", noise + 4.0, noise - 4.0, noise);
            }

            // 近 7 个自然日的每日统计：温度、PM2.5 日均值（覆盖优/良/轻度/中度/重度等级）
            LocalDateTime dayStart = LocalDate.now().atStartOfDay();
            double[] pm25Days = {28.0, 42.0, 55.0, 68.0, 88.0, 120.0, 180.0};
            for (int d = 0; d < 7; d++) {
                Date monitorTime = toDate(dayStart.minusDays(6 - d));
                double tempAvg = 21.0 + d * 1.2;
                envValue("temp", envAssetId, tempAvg, monitorTime, "day_time", tempAvg + 5.5, tempAvg - 6.0, tempAvg);
                double pm25Avg = pm25Days[d];
                envValue("pm25", envAssetId, pm25Avg, monitorTime, "day_time", pm25Avg + 22.0, Math.max(5.0, pm25Avg - 18.0), pm25Avg);
            }
            log.info("Seeded environment_value: 7 real_time + 72 hour_time + 14 day_time");
        }

        EnvironmentMonitorPoint pm25Point = environmentMonitorPointMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EnvironmentMonitorPoint>()
                        .eq(EnvironmentMonitorPoint::getPointCode, "pm25").last("LIMIT 1"));

        if (sprayTaskMapper.selectCount(null) == 0) {
            LocalDateTime start = LocalDate.now().plusDays(1).atTime(8, 0);
            Date startTime = toDate(start);
            SprayTask task = new SprayTask()
                    .setTaskName("1#楼每日降尘喷淋")
                    .setStartTime(startTime)
                    .setNextTime(startTime)
                    .setDuration(5)
                    .setCycle(1)
                    .setCycleUnit("DAYS")
                    .setLocationId(2)
                    .setIsEnable("0")
                    .setCreateTime(new Date());
            sprayTaskMapper.insert(task);
            log.info("Seeded spray_task: 1 disabled demo task");
        }

        if (spraySystemMapper.selectCount(null) == 0) {
            Date now = new Date();
            SpraySystem openRecord = new SpraySystem()
                    .setMonitorPointId(pm25Point == null ? null : pm25Point.getId())
                    .setLocationId(2)
                    .setEquipmentId(sprinklerId)
                    .setTriggerType("1")
                    .setOperationType("1")
                    .setOperationReason("监测点[1#楼PM2.5监测点]当前值 82.0 超过开启喷淋阈值，监测点触发喷淋设备开启")
                    .setOperationTime(new Date(now.getTime() - 3L * 60 * 60 * 1000));
            spraySystemMapper.insert(openRecord);
            SpraySystem closeRecord = new SpraySystem()
                    .setMonitorPointId(null)
                    .setLocationId(2)
                    .setEquipmentId(sprinklerId)
                    .setTriggerType("2")
                    .setOperationType("0")
                    .setOperationReason("喷淋任务[1#楼每日降尘喷淋]定时关闭，喷淋任务触发喷淋设备关闭")
                    .setOperationTime(new Date(now.getTime() - 2L * 60 * 60 * 1000));
            spraySystemMapper.insert(closeRecord);
            log.info("Seeded spray_system: 2 demo records");
        }
    }

    private void envPoint(String code, String name, String deviceCode, String unit,
                          Double alarmLower, Double alarmUpper,
                          Double warnLower, Double warnUpper,
                          String isSpraySystem, Double startSprayValue, Double closeSprayValue) {
        EnvironmentMonitorPoint point = new EnvironmentMonitorPoint()
                .setPointCode(code)
                .setPointName(name)
                .setDeviceCode(deviceCode)
                .setUnit(unit)
                .setAlarmLower(alarmLower == null ? null : BigDecimal.valueOf(alarmLower))
                .setAlarmUpper(alarmUpper == null ? null : BigDecimal.valueOf(alarmUpper))
                .setWarnLower(warnLower == null ? null : BigDecimal.valueOf(warnLower))
                .setWarnUpper(warnUpper == null ? null : BigDecimal.valueOf(warnUpper))
                .setIsSpraySystem(isSpraySystem)
                .setStartSprayValue(startSprayValue)
                .setCloseSprayValue(closeSprayValue);
        environmentMonitorPointMapper.insert(point);
    }

    private void envValue(String pointCode, int assetId, double value, Date monitorTime, String dateType,
                          Double maxValue, Double minValue, Double avgValue) {
        EnvironmentValue entity = new EnvironmentValue()
                .setMonitorPointCode(pointCode)
                .setAssetId(assetId)
                .setValue(value)
                .setMonitorTime(monitorTime)
                .setDateType(dateType)
                .setMaxValue(maxValue)
                .setMinValue(minValue)
                .setAvgValue(avgValue);
        environmentValueMapper.insert(entity);
    }

    private Date toDate(LocalDateTime time) {
        return Date.from(time.atZone(ZoneId.systemDefault()).toInstant());
    }

    private void ingestSeed(String deviceCode, Long pointId, BigDecimal value) {
        MonitorDataReq req = new MonitorDataReq();
        req.setDeviceCode(deviceCode);
        req.setPointId(pointId);
        req.setValue(value);
        req.setCollectTime(LocalDateTime.now().minusMinutes(5));
        req.setRawMessage("SEED");
        monitorDataService.ingest(req, "SEED");
    }
}