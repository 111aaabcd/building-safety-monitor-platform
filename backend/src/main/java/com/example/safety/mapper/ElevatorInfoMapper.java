package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.build.ElevatorInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ElevatorInfoMapper extends BaseMapper<ElevatorInfo> {
    List<ElevatorInfo> getAllElevator();

    ElevatorInfo getElevatorByAssetId(@Param("assetId") Integer assetId);
}