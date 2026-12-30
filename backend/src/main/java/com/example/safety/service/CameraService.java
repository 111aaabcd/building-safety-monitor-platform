package com.example.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.common.PageResult;
import com.example.safety.dto.CameraReq;
import com.example.safety.entity.Camera;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.mapper.CameraBaseMapper;
import com.example.safety.mapper.DeviceLocationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 旧版摄像头表 camera 的业务服务，继续服务 /api/cameras 页面、抓拍与 AI 分析；
 * 同时与任务 3-1 的 device_camera 表双向同步，保证摄像头台账一致。
 */
@Service
@RequiredArgsConstructor
public class CameraService extends ServiceImpl<CameraBaseMapper, Camera> {
    private final DeviceLocationMapper locationMapper;
    private final com.example.safety.camera.service.CameraService taskCameraService;

    public PageResult<Camera> pageCameras(String keyword, String status, long page, long size) {
        LambdaQueryWrapper<Camera> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Camera::getCameraCode, keyword.trim())
                    .or().like(Camera::getCameraName, keyword.trim()));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Camera::getStatus, status);
        }
        wrapper.orderByDesc(Camera::getId);
        Page<Camera> result = page(new Page<>(page, size), wrapper);
        enrich(result.getRecords());
        return PageResult.of(result);
    }

    public List<Camera> listAll() {
        List<Camera> list = lambdaQuery().orderByDesc(Camera::getId).list();
        enrich(list);
        return list;
    }

    public Camera getDetail(Long id) {
        Camera camera = getById(id);
        if (camera == null) {
            throw new BusinessException(404, "摄像头不存在");
        }
        enrich(List.of(camera));
        return camera;
    }

    @Transactional
    public Camera create(CameraReq req) {
        if (lambdaQuery().eq(Camera::getCameraCode, req.getCameraCode()).count() > 0) {
            throw new BusinessException("摄像头编码已存在");
        }
        Camera entity = new Camera();
        copy(req, entity);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        taskCameraService.syncFromLegacy(entity);
        return getDetail(entity.getId());
    }

    @Transactional
    public Camera update(Long id, CameraReq req) {
        Camera entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "摄像头不存在");
        }
        Long same = lambdaQuery().eq(Camera::getCameraCode, req.getCameraCode()).ne(Camera::getId, id).count();
        if (same > 0) {
            throw new BusinessException("摄像头编码已存在");
        }
        copy(req, entity);
        entity.setUpdateTime(LocalDateTime.now());
        updateById(entity);
        taskCameraService.syncFromLegacy(entity);
        return getDetail(id);
    }

    @Transactional
    public void delete(Long id) {
        Camera entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "摄像头不存在");
        }
        removeById(id);
        if (entity.getDeviceId() != null) {
            taskCameraService.deleteByAssetId(entity.getDeviceId());
        }
    }

    /** 设备新增且类型为摄像头时，同步创建旧版摄像头与任务 3-1 摄像头数据 */
    @Transactional
    public Camera createFromDevice(Device device) {
        Camera entity = new Camera();
        entity.setCameraCode(device.getDeviceCode());
        entity.setCameraName(device.getDeviceName());
        entity.setLocationId(device.getLocationId());
        entity.setDeviceId(device.getId());
        entity.setProtocol("RTSP");
        entity.setStatus("OFFLINE");
        entity.setAiEnabled(1);
        entity.setRemark("随摄像头设备自动创建");
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        taskCameraService.syncFromLegacy(entity);
        return entity;
    }

    /** 设备删除且类型为摄像头时，同步删除旧版摄像头与任务 3-1 摄像头数据 */
    @Transactional
    public void deleteByDeviceId(Long deviceId) {
        Camera entity = lambdaQuery().eq(Camera::getDeviceId, deviceId).one();
        if (entity != null) {
            removeById(entity.getId());
        }
        taskCameraService.deleteByAssetId(deviceId);
    }

    private void copy(CameraReq req, Camera entity) {
        entity.setCameraCode(req.getCameraCode());
        entity.setCameraName(req.getCameraName());
        entity.setLocationId(req.getLocationId());
        entity.setDeviceId(req.getDeviceId());
        entity.setStreamUrl(req.getStreamUrl());
        entity.setSnapshotUrl(req.getSnapshotUrl());
        entity.setProtocol(req.getProtocol() == null ? "RTSP" : req.getProtocol());
        entity.setStatus(req.getStatus() == null ? "OFFLINE" : req.getStatus());
        entity.setAiEnabled(req.getAiEnabled() == null ? 1 : req.getAiEnabled());
        entity.setRemark(req.getRemark());
    }

    private void enrich(List<Camera> cameras) {
        if (cameras.isEmpty()) {
            return;
        }
        Map<Long, String> locations = locationMapper.selectList(null).stream()
                .collect(Collectors.toMap(DeviceLocation::getId, DeviceLocation::getName));
        for (Camera camera : cameras) {
            camera.setLocationName(locations.get(camera.getLocationId()));
        }
    }
}