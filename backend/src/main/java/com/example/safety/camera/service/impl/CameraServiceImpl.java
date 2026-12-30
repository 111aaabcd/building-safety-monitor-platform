package com.example.safety.camera.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.aicameraserver.AICameraService;
import com.example.safety.aicameraserver.UpdateOperationEnum;
import com.example.safety.camera.service.CameraService;
import com.example.safety.common.BPage;
import com.example.safety.common.BusinessException;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceType;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.CameraParam;
import com.example.safety.mapper.CameraBaseMapper;
import com.example.safety.mapper.CameraMapper;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.DeviceTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 任务 3-1 摄像头 Service 实现：
 * 分页/详情走自定义 Mapper 关联查询；修改时校验摄像头存在、设备资产存在且为摄像头类型、assetId 唯一。
 */
@Service
@RequiredArgsConstructor
public class CameraServiceImpl extends ServiceImpl<CameraMapper, Camera> implements CameraService {
    private final DeviceMapper deviceMapper;
    private final DeviceTypeMapper deviceTypeMapper;
    private final CameraBaseMapper legacyCameraMapper;
    private final AICameraService aiCameraService;

    /**
     * 任务 3-2 要求：摄像头数据更新后同步通知 AICameraService 启停/重启拉流线程。
     */
    @Override
    public boolean updateById(Camera entity) {
        boolean updated = super.updateById(entity);
        if (updated && entity != null && entity.getId() != null) {
            Camera latest = getById(entity.getId());
            aiCameraService.updateCamera(latest != null ? latest : entity, UpdateOperationEnum.UPDATE);
        }
        return updated;
    }

    @Override
    public BPage<Camera> selectByPage(CameraParam cameraParam) {
        CameraParam param = cameraParam == null ? new CameraParam() : cameraParam;
        return getBaseMapper().selectByPage(param.parse(), param);
    }

    @Override
    public Camera getCameraById(Integer id) {
        if (id == null) {
            return null;
        }
        return getBaseMapper().selectCameraById(id);
    }

    @Override
    public Camera getByAssetId(Long assetId) {
        if (assetId == null) {
            return null;
        }
        return lambdaQuery().eq(Camera::getAssetId, assetId).one();
    }

    @Override
    @Transactional
    public void updateCamera(Camera camera) {
        if (camera == null || camera.getId() == null) {
            throw new BusinessException("摄像头ID不能为空");
        }
        Camera existing = getById(camera.getId());
        if (existing == null) {
            throw new BusinessException(404, "摄像头不存在");
        }

        boolean assetChanged = false;
        if (camera.getAssetId() != null && !camera.getAssetId().equals(existing.getAssetId())) {
            Device asset = deviceMapper.selectById(camera.getAssetId());
            if (asset == null) {
                throw new BusinessException("设备资产不存在：" + camera.getAssetId());
            }
            DeviceType type = asset.getTypeId() == null ? null : deviceTypeMapper.selectById(asset.getTypeId());
            if (!isCameraType(type)) {
                throw new BusinessException("设备资产不是摄像头类型，不能关联摄像头：" + camera.getAssetId());
            }
            Long duplicated = lambdaQuery()
                    .eq(Camera::getAssetId, camera.getAssetId())
                    .ne(Camera::getId, camera.getId())
                    .count();
            if (duplicated != null && duplicated > 0) {
                throw new BusinessException("设备资产ID已被其他摄像头关联，不能重复绑定");
            }
            existing.setAssetId(camera.getAssetId());
            assetChanged = true;
        }
        if (camera.getStatus() != null) {
            validateFlag(camera.getStatus(), "在线状态");
            existing.setStatus(camera.getStatus().trim());
        }
        if (camera.getIsEnable() != null) {
            validateFlag(camera.getIsEnable(), "启用状态");
            existing.setIsEnable(camera.getIsEnable().trim());
        }
        if (camera.getWvpOpenUrl() != null) {
            existing.setWvpOpenUrl(camera.getWvpOpenUrl().trim());
        }
        if (camera.getAiMonitorType() != null) {
            existing.setAiMonitorType(camera.getAiMonitorType().trim());
        }
        if (camera.getSort() != null) {
            existing.setSort(camera.getSort());
        }
        if (camera.getRemark() != null) {
            existing.setRemark(camera.getRemark());
        }
        updateById(existing);
        if (!assetChanged) {
            syncToLegacy(existing);
        }
    }

    @Override
    @Transactional
    public void syncFromLegacy(com.example.safety.entity.Camera legacy) {
        if (legacy == null || legacy.getDeviceId() == null) {
            return;
        }
        Camera taskCamera = getByAssetId(legacy.getDeviceId());
        String taskStatus = "ONLINE".equalsIgnoreCase(legacy.getStatus()) ? "1" : "0";
        if (taskCamera == null) {
            taskCamera = new Camera()
                    .setAssetId(legacy.getDeviceId())
                    .setStatus(taskStatus)
                    .setIsEnable("1")
                    .setWvpOpenUrl(legacy.getStreamUrl())
                    .setAiMonitorType(legacy.getAiEnabled() != null && legacy.getAiEnabled() == 1 ? "1,2,3,6" : null)
                    .setSort(0)
                    .setRemark(legacy.getRemark());
            save(taskCamera);
            aiCameraService.updateCamera(taskCamera, UpdateOperationEnum.ADD);
        } else {
            taskCamera.setStatus(taskStatus);
            if (legacy.getStreamUrl() != null) {
                taskCamera.setWvpOpenUrl(legacy.getStreamUrl());
            }
            if (legacy.getRemark() != null) {
                taskCamera.setRemark(legacy.getRemark());
            }
            updateById(taskCamera);
        }
    }

    @Override
    @Transactional
    public void deleteByAssetId(Long assetId) {
        if (assetId == null) {
            return;
        }
        Camera existing = getByAssetId(assetId);
        remove(new LambdaQueryWrapper<Camera>().eq(Camera::getAssetId, assetId));
        if (existing != null) {
            aiCameraService.updateCamera(existing, UpdateOperationEnum.DELETE);
        }
    }

    private void syncToLegacy(Camera taskCamera) {
        if (taskCamera == null || taskCamera.getAssetId() == null) {
            return;
        }
        com.example.safety.entity.Camera legacy = legacyCameraMapper.selectOne(
                new LambdaQueryWrapper<com.example.safety.entity.Camera>()
                        .eq(com.example.safety.entity.Camera::getDeviceId, taskCamera.getAssetId()));
        if (legacy == null) {
            return;
        }
        boolean online = "1".equals(taskCamera.getStatus()) && !"0".equals(taskCamera.getIsEnable());
        legacy.setStatus(online ? "ONLINE" : "OFFLINE");
        if (taskCamera.getWvpOpenUrl() != null) {
            legacy.setStreamUrl(taskCamera.getWvpOpenUrl());
        }
        if (taskCamera.getAiMonitorType() != null) {
            legacy.setAiEnabled(taskCamera.getAiMonitorType().isBlank() ? 0 : 1);
        }
        if (taskCamera.getRemark() != null) {
            legacy.setRemark(taskCamera.getRemark());
        }
        legacy.setUpdateTime(java.time.LocalDateTime.now());
        legacyCameraMapper.updateById(legacy);
    }

    private boolean isCameraType(DeviceType type) {
        if (type == null) {
            return false;
        }
        return "TYPE-CAMERA".equalsIgnoreCase(type.getTypeCode())
                || (type.getName() != null && type.getName().contains("摄像头"));
    }

    private void validateFlag(String value, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (!"0".equals(trimmed) && !"1".equals(trimmed)) {
            throw new BusinessException(label + "只能为 1 或 0");
        }
    }
}