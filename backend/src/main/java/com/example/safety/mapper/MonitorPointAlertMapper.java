package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.entity.build.MonitorPointAlert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface MonitorPointAlertMapper extends BaseMapper<MonitorPointAlert> {
    /**
     * 查询指定设备近 N 天每天的报警数量。
     */
    List<Map<String, Object>> getAlarmCountByEquipmentAndDays(
            @Param("equipmentId") Integer equipmentId,
            @Param("days") Integer days,
            @Param("alertType") String alertType);
}