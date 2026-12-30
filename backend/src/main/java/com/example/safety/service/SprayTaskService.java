package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.entity.environment.param.SprayTaskParam;

/** 任务 5-3 喷淋任务配置服务。 */
public interface SprayTaskService extends IService<SprayTask> {
    BPage<SprayTask> selectTaskByPage(SprayTaskParam param);

    /** 新增或修改喷淋任务配置（id 为空新增，id 非空修改）。 */
    SprayTask saveTask(SprayTask task);

    /** 根据任务 ID 删除配置，任务不存在时抛出异常。 */
    boolean deleteTask(Integer id);
}