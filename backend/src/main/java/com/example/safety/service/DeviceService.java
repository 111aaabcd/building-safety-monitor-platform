package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.aicameraserver.UpdateOperationEnum;
import com.example.safety.common.BusinessException;
import com.example.safety.common.PageResult;
import com.example.safety.dto.DeviceReq;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.entity.DeviceType;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.ElevatorInfoMapper;
import com.example.safety.mapper.TowerInfoMapper;
import com.example.safety.tcp.handle.ElevatorInfoDataProcessHandle;
import com.example.safety.tcp.handle.TowerDataProcessHandle;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 设备服务（对应任务书的 EquipmentAssetsService）：
 * 新增/修改/删除设备时，除摄像头外，同时维护塔吊 tower_info、升降机 elevator_info，
 * 并同步通知 TowerDataProcessHandle / ElevatorInfoDataProcessHandle 的设备对接码缓存。
 */
@Service
@RequiredArgsConstructor
public class DeviceService extends ServiceImpl<DeviceMapper, Device> {
    private final DeviceLocationService locationService;
    private final DeviceTypeService typeService;
    private final DeviceOnlineService onlineService;
    private final CameraService cameraService;
    private final BuildTypeResolver buildTypeResolver;
    private final TowerInfoMapper towerInfoMapper;
    private final ElevatorInfoMapper elevatorInfoMapper;
    private final TowerDataProcessHandle towerDataProcessHandle;
    private final ElevatorInfoDataProcessHandle elevatorInfoDataProcessHandle;
    private final ObjectMapper objectMapper;

    public PageResult<Device> pageDevices(String keyword, Long locationId, Long typeId, String status,
                                          long page, long size) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Device::getDeviceCode, keyword.trim())
                    .or().like(Device::getDeviceName, keyword.trim()));
        }
        if (locationId != null) {
            wrapper.eq(Device::getLocationId, locationId);
        }
        if (typeId != null) {
            wrapper.eq(Device::getTypeId, typeId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Device::getStatus, status);
        }
        wrapper.orderByDesc(Device::getId);
        Page<Device> result = page(new Page<>(page, size), wrapper);
        enrich(result.getRecords());
        return PageResult.of(result);
    }

    public List<Device> listAll() {
        List<Device> list = lambdaQuery().orderByDesc(Device::getId).list();
        enrich(list);
        return list;
    }

    /** 任务 4-4：高支模/深基坑按设备类型查询设备列表（带区域名称）。 */
    public List<Device> listByTypeId(Long typeId) {
        if (typeId == null) {
            return List.of();
        }
        List<Device> list = lambdaQuery().eq(Device::getTypeId, typeId).orderByDesc(Device::getId).list();
        enrich(list);
        return list;
    }

    public Device getDetail(Long id) {
        Device device = getById(id);
        if (device == null) {
            throw new BusinessException(404, "设备不存在");
        }
        enrich(List.of(device));
        return device;
    }

    public Device getByCode(String deviceCode) {
        return lambdaQuery().eq(Device::getDeviceCode, deviceCode).one();
    }

    @Transactional
    public Device create(DeviceReq req) {
        if (getByCode(req.getDeviceCode()) != null) {
            throw new BusinessException("设备编码已存在");
        }
        validateRefs(req);
        Device entity = new Device();
        copy(req, entity);
        entity.setStatus("OFFLINE");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        // 任务 3-1：设备类型为摄像头时，同步创建摄像头数据
        if (isCameraType(entity.getTypeId())) {
            cameraService.createFromDevice(entity);
        }
        // 任务 4-1：设备类型为塔吊/升降机时，同步创建专项基础信息
        if (buildTypeResolver.isTower(entity.getTypeId())) {
            createTowerInfo(entity, req.getExtraParams());
        } else if (buildTypeResolver.isElevator(entity.getTypeId())) {
            createElevatorInfo(entity, req.getExtraParams());
        }
        return getDetail(entity.getId());
    }

    @Transactional
    public Device update(Long id, DeviceReq req) {
        Device entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "设备不存在");
        }
        Long oldTypeId = entity.getTypeId();
        String oldCode = entity.getDeviceCode();
        Device sameCode = getByCode(req.getDeviceCode());
        if (sameCode != null && !sameCode.getId().equals(id)) {
            throw new BusinessException("设备编码已存在");
        }
        validateRefs(req);
        copy(req, entity);
        entity.setUpdateTime(LocalDateTime.now());
        updateById(entity);

        // 设备类型在“摄像头/非摄像头”之间切换时，同步新增或删除摄像头数据
        boolean wasCamera = isCameraType(oldTypeId);
        boolean nowCamera = isCameraType(req.getTypeId());
        if (!wasCamera && nowCamera) {
            cameraService.createFromDevice(entity);
        } else if (wasCamera && !nowCamera) {
            cameraService.deleteByDeviceId(id);
        }
        syncBuildAfterUpdate(entity, oldTypeId, oldCode, req.getExtraParams());
        return getDetail(id);
    }

    @Transactional
    public void delete(Long id) {
        Device entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "设备不存在");
        }
        Long typeId = entity.getTypeId();
        String oldCode = entity.getDeviceCode();
        removeById(id);
        // 任务 3-1：删除摄像头类型设备时，同步删除摄像头数据
        if (isCameraType(typeId)) {
            cameraService.deleteByDeviceId(id);
        }
        // 任务 4-1：删除塔吊/升降机设备时，同步删除专项基础信息与处理器缓存
        if (buildTypeResolver.isTower(typeId)) {
            towerInfoMapper.delete(new LambdaQueryWrapper<TowerInfo>().eq(TowerInfo::getAssetId, safeInt(id)));
            towerDataProcessHandle.syncTower(null, oldCode, UpdateOperationEnum.DELETE);
        } else if (buildTypeResolver.isElevator(typeId)) {
            elevatorInfoMapper.delete(new LambdaQueryWrapper<ElevatorInfo>().eq(ElevatorInfo::getAssetId, safeInt(id)));
            elevatorInfoDataProcessHandle.syncElevator(null, oldCode, UpdateOperationEnum.DELETE);
        }
    }

    @Transactional
    public Device markOnline(String deviceCode, String source, String message) {
        Device device = getByCode(deviceCode);
        if (device == null) {
            throw new BusinessException(404, "设备编码不存在：" + deviceCode);
        }
        boolean transition = !"ONLINE".equals(device.getStatus());
        device.setStatus("ONLINE");
        device.setLastOnlineTime(LocalDateTime.now());
        device.setUpdateTime(LocalDateTime.now());
        updateById(device);
        if (transition) {
            onlineService.record(device, "ONLINE", source, message);
        }
        return device;
    }

    @Transactional
    public Device markOffline(Long id, String source, String message) {
        Device device = getById(id);
        if (device == null) {
            throw new BusinessException(404, "设备不存在");
        }
        boolean transition = !"OFFLINE".equals(device.getStatus());
        device.setStatus("OFFLINE");
        device.setUpdateTime(LocalDateTime.now());
        updateById(device);
        if (transition) {
            onlineService.record(device, "OFFLINE", source, message);
        }
        return device;
    }

    private void syncBuildAfterUpdate(Device entity, Long oldTypeId, String oldCode, Map<String, String> extraParams) {
        boolean wasTower = buildTypeResolver.isTower(oldTypeId);
        boolean nowTower = buildTypeResolver.isTower(entity.getTypeId());
        boolean wasElevator = buildTypeResolver.isElevator(oldTypeId);
        boolean nowElevator = buildTypeResolver.isElevator(entity.getTypeId());

        if (wasTower && !nowTower) {
            towerInfoMapper.delete(new LambdaQueryWrapper<TowerInfo>().eq(TowerInfo::getAssetId, safeInt(entity.getId())));
            towerDataProcessHandle.syncTower(null, oldCode, UpdateOperationEnum.DELETE);
        } else if (!wasTower && nowTower) {
            createTowerInfo(entity, extraParams);
        } else if (nowTower) {
            updateTowerInfo(entity, extraParams, oldCode);
        }

        if (wasElevator && !nowElevator) {
            elevatorInfoMapper.delete(new LambdaQueryWrapper<ElevatorInfo>().eq(ElevatorInfo::getAssetId, safeInt(entity.getId())));
            elevatorInfoDataProcessHandle.syncElevator(null, oldCode, UpdateOperationEnum.DELETE);
        } else if (!wasElevator && nowElevator) {
            createElevatorInfo(entity, extraParams);
        } else if (nowElevator) {
            updateElevatorInfo(entity, extraParams, oldCode);
        }
    }

    private void createTowerInfo(Device device, Map<String, String> params) {
        TowerInfo info = new TowerInfo();
        info.setForwardArmLength(50.0);
        info.setBackwardArmLength(15.0);
        info.setMaxHeight(100.0);
        info.setRatedLoad(6.0);
        info.setMaxLoad(8.0);
        info.setRatedMoment(60.0);
        applyTowerParams(info, params);
        info.setId(null);
        info.setAssetId(safeInt(device.getId()));
        towerInfoMapper.insert(info);
        syncTowerHandle(device, null, UpdateOperationEnum.ADD);
    }

    private void updateTowerInfo(Device device, Map<String, String> params, String oldCode) {
        TowerInfo info = towerInfoMapper.selectOne(new LambdaQueryWrapper<TowerInfo>()
                .eq(TowerInfo::getAssetId, safeInt(device.getId())));
        if (info == null) {
            createTowerInfo(device, params);
            return;
        }
        if (params != null && !params.isEmpty()) {
            applyTowerParams(info, params);
            info.setAssetId(safeInt(device.getId()));
            towerInfoMapper.updateById(info);
        }
        syncTowerHandle(device, oldCode, UpdateOperationEnum.UPDATE);
    }

    private void syncTowerHandle(Device device, String oldCode, UpdateOperationEnum operation) {
        TowerInfo enriched = towerInfoMapper.getTowerByAssetId(safeInt(device.getId()));
        if (enriched == null) {
            return;
        }
        towerDataProcessHandle.syncTower(enriched, oldCode, operation);
    }

    private void createElevatorInfo(Device device, Map<String, String> params) {
        ElevatorInfo info = new ElevatorInfo();
        info.setRatedWeight(2.0);
        info.setBasicHeight(1.5);
        info.setAscendingSpeed(1.0);
        info.setRatedLoad(8);
        info.setCabinSize(1.5);
        info.setMaxAscendingHeight(100.0);
        applyElevatorParams(info, params);
        info.setId(null);
        info.setAssetId(safeInt(device.getId()));
        elevatorInfoMapper.insert(info);
        syncElevatorHandle(device, null, UpdateOperationEnum.ADD);
    }

    private void updateElevatorInfo(Device device, Map<String, String> params, String oldCode) {
        ElevatorInfo info = elevatorInfoMapper.selectOne(new LambdaQueryWrapper<ElevatorInfo>()
                .eq(ElevatorInfo::getAssetId, safeInt(device.getId())));
        if (info == null) {
            createElevatorInfo(device, params);
            return;
        }
        if (params != null && !params.isEmpty()) {
            applyElevatorParams(info, params);
            info.setAssetId(safeInt(device.getId()));
            elevatorInfoMapper.updateById(info);
        }
        syncElevatorHandle(device, oldCode, UpdateOperationEnum.UPDATE);
    }

    private void syncElevatorHandle(Device device, String oldCode, UpdateOperationEnum operation) {
        ElevatorInfo enriched = elevatorInfoMapper.getElevatorByAssetId(safeInt(device.getId()));
        if (enriched == null) {
            return;
        }
        elevatorInfoDataProcessHandle.syncElevator(enriched, oldCode, operation);
    }

    private void applyTowerParams(TowerInfo info, Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return;
        }
        try {
            TowerInfo temp = objectMapper.convertValue(params, TowerInfo.class);
            if (temp.getForwardArmLength() != null) info.setForwardArmLength(temp.getForwardArmLength());
            if (temp.getBackwardArmLength() != null) info.setBackwardArmLength(temp.getBackwardArmLength());
            if (temp.getMaxHeight() != null) info.setMaxHeight(temp.getMaxHeight());
            if (temp.getRatedLoad() != null) info.setRatedLoad(temp.getRatedLoad());
            if (temp.getMaxLoad() != null) info.setMaxLoad(temp.getMaxLoad());
            if (temp.getRatedMoment() != null) info.setRatedMoment(temp.getRatedMoment());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("塔吊参数格式错误：" + ex.getMessage());
        }
    }

    private void applyElevatorParams(ElevatorInfo info, Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return;
        }
        try {
            ElevatorInfo temp = objectMapper.convertValue(params, ElevatorInfo.class);
            if (temp.getRatedWeight() != null) info.setRatedWeight(temp.getRatedWeight());
            if (temp.getBasicHeight() != null) info.setBasicHeight(temp.getBasicHeight());
            if (temp.getAscendingSpeed() != null) info.setAscendingSpeed(temp.getAscendingSpeed());
            if (temp.getRatedLoad() != null) info.setRatedLoad(temp.getRatedLoad());
            if (temp.getCabinSize() != null) info.setCabinSize(temp.getCabinSize());
            if (temp.getMaxAscendingHeight() != null) info.setMaxAscendingHeight(temp.getMaxAscendingHeight());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("升降机参数格式错误：" + ex.getMessage());
        }
    }

    private int safeInt(Long value) {
        return value == null ? 0 : value.intValue();
    }

    private void validateRefs(DeviceReq req) {
        if (locationService.getById(req.getLocationId()) == null) {
            throw new BusinessException("所属区域不存在");
        }
        if (typeService.getById(req.getTypeId()) == null) {
            throw new BusinessException("设备类型不存在");
        }
    }

    private void copy(DeviceReq req, Device entity) {
        entity.setDeviceCode(req.getDeviceCode());
        entity.setDeviceName(req.getDeviceName());
        entity.setLocationId(req.getLocationId());
        entity.setTypeId(req.getTypeId());
        entity.setModel(req.getModel());
        entity.setIpAddress(req.getIpAddress());
        entity.setInstallTime(req.getInstallTime());
        entity.setRemark(req.getRemark());
    }

    private void enrich(List<Device> devices) {
        if (devices.isEmpty()) {
            return;
        }
        Map<Long, String> locations = locationService.list().stream()
                .collect(Collectors.toMap(DeviceLocation::getId, DeviceLocation::getName));
        Map<Long, String> types = typeService.list().stream()
                .collect(Collectors.toMap(DeviceType::getId, DeviceType::getName));
        for (Device device : devices) {
            device.setLocationName(locations.get(device.getLocationId()));
            device.setTypeName(types.get(device.getTypeId()));
            // 任务 4：设备详情/列表带回塔吊或升降机专项参数（对应 extraParams）
            if (buildTypeResolver.isTower(device.getTypeId())) {
                TowerInfo info = towerInfoMapper.selectOne(new LambdaQueryWrapper<TowerInfo>()
                        .eq(TowerInfo::getAssetId, safeInt(device.getId())));
                if (info != null) {
                    device.setExtraParams(toExtraParams(info));
                }
            } else if (buildTypeResolver.isElevator(device.getTypeId())) {
                ElevatorInfo info = elevatorInfoMapper.selectOne(new LambdaQueryWrapper<ElevatorInfo>()
                        .eq(ElevatorInfo::getAssetId, safeInt(device.getId())));
                if (info != null) {
                    device.setExtraParams(toExtraParams(info));
                }
            }
        }
    }

    private Map<String, String> toExtraParams(Object info) {
        Map<String, Object> map = objectMapper.convertValue(info, new TypeReference<Map<String, Object>>() {});
        Map<String, String> result = new LinkedHashMap<>();
        map.forEach((k, v) -> result.put(k, v == null ? null : String.valueOf(v)));
        return result;
    }

    private boolean isCameraType(Long typeId) {
        if (typeId == null) {
            return false;
        }
        DeviceType type = typeService.getById(typeId);
        if (type == null) {
            return false;
        }
        return "TYPE-CAMERA".equalsIgnoreCase(type.getTypeCode())
                || (type.getName() != null && type.getName().contains("摄像头"));
    }
}