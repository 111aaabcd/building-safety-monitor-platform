package com.example.safety.controller.camera;

import com.example.safety.camera.service.CameraService;
import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.CameraParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 任务 3-1 摄像头接口：
 * POST /camera/list        分页查询摄像头列表（支持设备名称/编号模糊、位置、在线/启用状态筛选）
 * POST /camera/get/{id}    查询摄像头详情（关联设备资产与位置信息）
 * POST /camera/update      修改摄像头信息（校验 device_camera.asset_id 唯一性，排除当前记录）
 * 同时提供 /api/camera/** 别名，方便经 Vite 代理访问。
 */
@RestController("task31CameraController")
@RequestMapping({"/camera", "/api/camera"})
@RequiredArgsConstructor
public class CameraController {
    private final CameraService cameraService;

    @PostMapping("/list")
    public Result<BPage<Camera>> list(@RequestBody(required = false) CameraParam cameraParam) {
        BPage<Camera> list = cameraService.selectByPage(cameraParam);
        return Result.ok(list);
    }

    @PostMapping("/get/{id}")
    public Result<Camera> get(@PathVariable("id") Integer id) {
        Camera camera = cameraService.getCameraById(id);
        if (camera == null) {
            return Result.error(404, "摄像头不存在");
        }
        return Result.ok(camera);
    }

    @PostMapping("/update")
    public Result<Void> updateById(@RequestBody Camera camera) {
        if (camera == null || camera.getId() == null) {
            return Result.error(500, "摄像头ID不能为空");
        }
        cameraService.updateCamera(camera);
        return Result.ok();
    }
}