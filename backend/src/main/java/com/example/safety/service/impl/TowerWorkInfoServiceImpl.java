package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BuildParamUtils;
import com.example.safety.common.PageUtil;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.entity.build.param.TowerInfoParam;
import com.example.safety.mapper.TowerWorkInfoMapper;
import com.example.safety.service.TowerWorkInfoService;
import org.springframework.stereotype.Service;

@Service
public class TowerWorkInfoServiceImpl extends ServiceImpl<TowerWorkInfoMapper, TowerWorkInfo> implements TowerWorkInfoService {
    @Override
    public BPage<TowerWorkInfo> pageWork(TowerInfoParam param) {
        TowerInfoParam p = param == null ? new TowerInfoParam() : param;
        LambdaQueryWrapper<TowerWorkInfo> wrapper = new LambdaQueryWrapper<>();
        Integer assetId = BuildParamUtils.parseAssetId(p.getAssetId());
        if (assetId != null) {
            wrapper.eq(TowerWorkInfo::getAssetId, assetId);
        }
        if (p.getStartTime() != null) {
            wrapper.ge(TowerWorkInfo::getStartTime, p.getStartTime());
        }
        if (p.getEndTime() != null) {
            wrapper.le(TowerWorkInfo::getStartTime, p.getEndTime());
        }
        wrapper.orderByDesc(TowerWorkInfo::getStartTime).orderByDesc(TowerWorkInfo::getId);
        Page<TowerWorkInfo> result = page(new Page<>(p.resolvePageNum(), p.resolvePageSize()), wrapper);
        return PageUtil.toBPage(result);
    }
}