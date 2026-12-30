package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.mapper.TowerInfoMapper;
import com.example.safety.service.TowerInfoService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TowerInfoServiceImpl extends ServiceImpl<TowerInfoMapper, TowerInfo> implements TowerInfoService {
    @Override
    public List<TowerInfo> getTowerList() {
        return getBaseMapper().getTowerList();
    }
}