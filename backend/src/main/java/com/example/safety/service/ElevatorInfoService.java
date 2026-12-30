package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.entity.build.ElevatorInfo;

import java.util.List;

public interface ElevatorInfoService extends IService<ElevatorInfo> {
    List<ElevatorInfo> getAllElevator();
}