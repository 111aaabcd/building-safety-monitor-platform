package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.build.TowerInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TowerInfoMapper extends BaseMapper<TowerInfo> {
    List<TowerInfo> getTowerList();

    TowerInfo getTowerByAssetId(@Param("assetId") Integer assetId);
}