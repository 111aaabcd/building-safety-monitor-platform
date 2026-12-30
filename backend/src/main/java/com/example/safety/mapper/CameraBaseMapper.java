package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.Camera;

/**
 * 旧版摄像头表 camera 的基础 Mapper（供设备联动、抓拍与 AI 分析页面使用）。
 * 任务 3-1 的 device_camera 表对应的是本包中的另一个 CameraMapper。
 */
public interface CameraBaseMapper extends BaseMapper<Camera> {
}