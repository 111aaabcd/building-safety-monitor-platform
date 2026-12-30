package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.common.BPage;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.param.AiAlertParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 任务 3-3 AI 监测报警记录 Mapper。
 */
@Mapper
public interface AiAlertMapper extends BaseMapper<AiAlert> {
    BPage<AiAlert> selectPage(BPage<AiAlert> parse, @Param("data") AiAlertParam aiAlertParam);

    AiAlert getAiAlertById(@Param("id") Integer id);
}