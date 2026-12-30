package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.build.ElevatorWorkInfo;
import com.example.safety.entity.build.param.ElevatorInfoParam;

public interface ElevatorWorkInfoService extends IService<ElevatorWorkInfo> {
    BPage<ElevatorWorkInfo> pageWork(ElevatorInfoParam param);
}