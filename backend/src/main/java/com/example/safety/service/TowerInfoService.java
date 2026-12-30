package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.entity.build.TowerInfo;

import java.util.List;

public interface TowerInfoService extends IService<TowerInfo> {
    List<TowerInfo> getTowerList();
}