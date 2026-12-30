package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.mapper.ElevatorInfoMapper;
import com.example.safety.service.ElevatorInfoService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ElevatorInfoServiceImpl extends ServiceImpl<ElevatorInfoMapper, ElevatorInfo> implements ElevatorInfoService {
    @Override
    public List<ElevatorInfo> getAllElevator() {
        return getBaseMapper().getAllElevator();
    }
}