package com.example.safety.camera.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.camera.AIDetectionResult;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.Camera;
import com.example.safety.entity.camera.param.AiAlertParam;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 任务 3-3 AI 监测报警记录服务。
 */
public interface AiAlertService extends IService<AiAlert> {
    BPage<AiAlert> selectPage(AiAlertParam aiAlertParam);

    Integer insertByCamera(List<AIDetectionResult> results, Camera camera, BufferedImage image);

    AiAlert getAiAlertById(Integer id);
}