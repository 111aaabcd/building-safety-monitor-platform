package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.common.BPage;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.CameraParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 任务 3-1 摄像头设备 Mapper：device_camera 与设备资产/位置视图关联查询。
 */
@Mapper
public interface CameraMapper extends BaseMapper<Camera> {
    BPage<Camera> selectByPage(BPage<Camera> parse, @Param("data") CameraParam cameraParam);

    Camera selectCameraById(Integer id);
}