package com.example.safety.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.safety.common.BPage;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.param.SpraySystemParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 任务 5-3 喷淋记录 Mapper。 */
@Mapper
public interface SpraySystemMapper extends BaseMapper<SpraySystem> {
    /** 喷淋记录分页查询：关联环境监测点名称、喷淋设备名称与位置名称。 */
    BPage<SpraySystem> selectByPage(BPage<SpraySystem> page, @Param("data") SpraySystemParam param);
}