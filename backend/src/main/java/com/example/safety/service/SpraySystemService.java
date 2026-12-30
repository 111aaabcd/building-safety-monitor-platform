package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.param.SpraySystemParam;

/** 任务 5-3 喷淋记录服务。 */
public interface SpraySystemService extends IService<SpraySystem> {
    BPage<SpraySystem> selectByPage(SpraySystemParam param);
}