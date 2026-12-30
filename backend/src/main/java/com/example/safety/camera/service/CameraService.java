package com.example.safety.camera.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.CameraParam;

/**
 * 任务 3-1 摄像头设备 Service 接口。
 */
public interface CameraService extends IService<Camera> {
    BPage<Camera> selectByPage(CameraParam cameraParam);

    Camera getCameraById(Integer id);

    Camera getByAssetId(Long assetId);

    void updateCamera(Camera camera);

    /** 旧版摄像头表 camera 数据变化时，同步到任务 3-1 的 device_camera 表 */
    void syncFromLegacy(com.example.safety.entity.Camera legacy);

    /** 摄像头设备删除时，删除其 device_camera 记录 */
    void deleteByAssetId(Long assetId);
}