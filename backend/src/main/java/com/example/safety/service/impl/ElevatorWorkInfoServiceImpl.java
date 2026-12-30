package com.example.safety.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BuildParamUtils;
import com.example.safety.common.PageUtil;
import com.example.safety.entity.build.ElevatorWorkInfo;
import com.example.safety.entity.build.param.ElevatorInfoParam;
import com.example.safety.mapper.ElevatorWorkInfoMapper;
import com.example.safety.service.ElevatorWorkInfoService;
import org.springframework.stereotype.Service;

@Service
public class ElevatorWorkInfoServiceImpl extends ServiceImpl<ElevatorWorkInfoMapper, ElevatorWorkInfo> implements ElevatorWorkInfoService {
    @Override
    public BPage<ElevatorWorkInfo> pageWork(ElevatorInfoParam param) {
        ElevatorInfoParam p = param == null ? new ElevatorInfoParam() : param;
        LambdaQueryWrapper<ElevatorWorkInfo> wrapper = new LambdaQueryWrapper<>();
        Integer assetId = BuildParamUtils.parseAssetId(p.getAssetId());
        if (assetId != null) {
            wrapper.eq(ElevatorWorkInfo::getAssetId, assetId);
        }
        if (p.getStartTime() != null) {
            wrapper.ge(ElevatorWorkInfo::getStartTime, p.getStartTime());
        }
        if (p.getEndTime() != null) {
            wrapper.le(ElevatorWorkInfo::getStartTime, p.getEndTime());
        }
        wrapper.orderByDesc(ElevatorWorkInfo::getStartTime).orderByDesc(ElevatorWorkInfo::getId);
        Page<ElevatorWorkInfo> result = page(new Page<>(p.resolvePageNum(), p.resolvePageSize()), wrapper);
        return PageUtil.toBPage(result);
    }
}