package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.safety.common.BPage;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.entity.build.param.TowerInfoParam;

public interface TowerWorkInfoService extends IService<TowerWorkInfo> {
    BPage<TowerWorkInfo> pageWork(TowerInfoParam param);
}