package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.build.MonitorValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MonitorPointValueMapper extends BaseMapper<MonitorValue> {
    List<MonitorValue> getMonitorPointByAssetId(@Param("id") Integer id);
}