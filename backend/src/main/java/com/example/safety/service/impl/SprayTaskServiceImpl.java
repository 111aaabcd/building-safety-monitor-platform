package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BPage;
import com.example.safety.common.BusinessException;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.entity.environment.param.SprayTaskParam;
import com.example.safety.mapper.DeviceLocationMapper;
import com.example.safety.mapper.SprayTaskMapper;
import com.example.safety.service.SprayTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SprayTaskServiceImpl extends ServiceImpl<SprayTaskMapper, SprayTask> implements SprayTaskService {
    private static final Set<String> CYCLE_UNITS = Set.of("MINUTES", "HOURS", "DAYS", "WEEKS", "MONTHS");

    private final DeviceLocationMapper deviceLocationMapper;

    @Override
    public BPage<SprayTask> selectTaskByPage(SprayTaskParam param) {
        SprayTaskParam query = param == null ? new SprayTaskParam() : param;
        if (query.getTaskName() != null) query.setTaskName(query.getTaskName().trim());
        if (query.getIsEnable() != null) query.setIsEnable(query.getIsEnable().trim());
        return getBaseMapper().selectTaskByPage(query.parse(), query);
    }

    @Override
    @Transactional
    public SprayTask saveTask(SprayTask input) {
        if (input == null) {
            throw new BusinessException(400, "喷淋任务不能为空");
        }
        SprayTask target;
        if (input.getId() == null) {
            target = new SprayTask();
            target.setCreateTime(new Date());
            copyNonNull(input, target);
        } else {
            target = getById(input.getId());
            if (target == null) {
                throw new BusinessException(404, "喷淋任务不存在");
            }
            copyNonNull(input, target);
        }
        if (input.getNextTime() == null) {
            // 任务书约定：未指定下次执行时间时，以启动时间作为首次执行时间
            if (input.getId() == null || input.getStartTime() != null) {
                target.setNextTime(target.getStartTime());
            }
        }
        validate(target);
        if (!saveOrUpdate(target)) {
            throw new BusinessException(500, "喷淋任务保存失败");
        }
        return getById(target.getId());
    }

    @Override
    @Transactional
    public boolean deleteTask(Integer id) {
        if (id == null) {
            throw new BusinessException(400, "任务ID不能为空");
        }
        if (getById(id) == null) {
            throw new BusinessException(404, "喷淋任务不存在");
        }
        return removeById(id);
    }

    private void copyNonNull(SprayTask from, SprayTask to) {
        if (from.getTaskName() != null) to.setTaskName(from.getTaskName().trim());
        if (from.getStartTime() != null) to.setStartTime(from.getStartTime());
        if (from.getNextTime() != null) to.setNextTime(from.getNextTime());
        if (from.getDuration() != null) to.setDuration(from.getDuration());
        if (from.getCycle() != null) to.setCycle(from.getCycle());
        if (from.getCycleUnit() != null) to.setCycleUnit(from.getCycleUnit().trim().toUpperCase(Locale.ROOT));
        if (from.getLocationId() != null) to.setLocationId(from.getLocationId());
        if (from.getIsEnable() != null) to.setIsEnable(from.getIsEnable().trim());
    }

    private void validate(SprayTask task) {
        if (task.getTaskName() == null || task.getTaskName().isBlank()) {
            throw new BusinessException(400, "任务名称不能为空");
        }
        if (task.getStartTime() == null) {
            throw new BusinessException(400, "启动时间不能为空");
        }
        if (task.getDuration() == null || task.getDuration() <= 0) {
            throw new BusinessException(400, "喷淋时长必须大于0分钟");
        }
        if (task.getCycle() == null || task.getCycle() <= 0) {
            throw new BusinessException(400, "执行周期必须大于0");
        }
        if (task.getCycleUnit() == null || !CYCLE_UNITS.contains(task.getCycleUnit())) {
            throw new BusinessException(400, "执行周期单位仅支持 MINUTES/HOURS/DAYS/WEEKS/MONTHS");
        }
        if (task.getLocationId() == null) {
            throw new BusinessException(400, "位置ID不能为空");
        }
        DeviceLocation location = deviceLocationMapper.selectById(task.getLocationId().longValue());
        if (location == null) {
            throw new BusinessException(400, "喷淋任务位置不存在");
        }
        task.setLocationName(location.getName());
        if (!"0".equals(task.getIsEnable()) && !"1".equals(task.getIsEnable())) {
            throw new BusinessException(400, "启停状态只能是 0（禁用）或 1（启用）");
        }
    }
}