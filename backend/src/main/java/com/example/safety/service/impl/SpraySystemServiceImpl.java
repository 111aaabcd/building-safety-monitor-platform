package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.param.SpraySystemParam;
import com.example.safety.mapper.SpraySystemMapper;
import com.example.safety.service.SpraySystemService;
import org.springframework.stereotype.Service;

@Service
public class SpraySystemServiceImpl extends ServiceImpl<SpraySystemMapper, SpraySystem>
        implements SpraySystemService {
    @Override
    public BPage<SpraySystem> selectByPage(SpraySystemParam param) {
        SpraySystemParam query = param == null ? new SpraySystemParam() : param;
        if (query.getAssetName() != null) query.setAssetName(query.getAssetName().trim());
        if (query.getLocationName() != null) query.setLocationName(query.getLocationName().trim());
        if (query.getOperationType() != null) query.setOperationType(query.getOperationType().trim());
        return getBaseMapper().selectByPage(query.parse(), query);
    }
}