package com.example.safety.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.entity.AdminUser;
import com.example.safety.entity.environment.EnvironmentMonitorPoint;
import com.example.safety.mapper.EnvironmentMonitorPointMapper;
import com.example.safety.security.LoginUser;
import com.example.safety.security.SecurityUtils;
import com.example.safety.service.AdminUserService;
import com.example.safety.service.EnvironmentMonitorPointService;
import com.example.safety.tcp.handle.EnvironmentDataProcessHandle;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EnvironmentMonitorPointServiceImpl extends ServiceImpl<EnvironmentMonitorPointMapper, EnvironmentMonitorPoint>
        implements EnvironmentMonitorPointService {
    private final AdminUserService adminUserService;
    private final EnvironmentDataProcessHandle environmentDataProcessHandle;

    @Override
    public List<EnvironmentMonitorPoint> listPoints() {
        List<EnvironmentMonitorPoint> list = lambdaQuery().orderByAsc(EnvironmentMonitorPoint::getId).list();
        Map<Long, String> names = new LinkedHashMap<>();
        for (AdminUser user : adminUserService.list()) {
            names.put(user.getId(), user.getRealName() == null || user.getRealName().isBlank()
                    ? user.getUsername() : user.getRealName());
        }
        for (EnvironmentMonitorPoint point : list) {
            if (point.getUpdateUserId() != null) {
                point.setUpdateUserName(names.get(point.getUpdateUserId()));
            }
        }
        return list;
    }

    @Override
    public EnvironmentMonitorPoint updatePoint(EnvironmentMonitorPoint input) {
        if (input == null || input.getId() == null) {
            throw new BusinessException(400, "监测点ID不能为空");
        }
        EnvironmentMonitorPoint existing = getById(input.getId());
        if (existing == null) {
            throw new BusinessException(404, "环境监测点不存在");
        }
        // 监测点编码是监测值的关联键，固定不可修改；只允许维护名称、设备、阈值、喷淋联动配置
        if (input.getPointName() != null && !input.getPointName().isBlank()) {
            existing.setPointName(input.getPointName().trim());
        }
        if (input.getDeviceCode() != null) {
            existing.setDeviceCode(input.getDeviceCode().trim());
        }
        if (input.getUnit() != null && !input.getUnit().isBlank()) {
            existing.setUnit(input.getUnit().trim());
        }
        if (input.getAlarmUpper() != null) existing.setAlarmUpper(input.getAlarmUpper());
        if (input.getAlarmLower() != null) existing.setAlarmLower(input.getAlarmLower());
        if (input.getWarnUpper() != null) existing.setWarnUpper(input.getWarnUpper());
        if (input.getWarnLower() != null) existing.setWarnLower(input.getWarnLower());
        if (input.getIsSpraySystem() != null) existing.setIsSpraySystem(input.getIsSpraySystem().trim());
        if (input.getStartSprayValue() != null) existing.setStartSprayValue(input.getStartSprayValue());
        if (input.getCloseSprayValue() != null) existing.setCloseSprayValue(input.getCloseSprayValue());
        validateThresholds(existing);
        if (existing.getIsSpraySystem() != null && !"0".equals(existing.getIsSpraySystem())
                && !"1".equals(existing.getIsSpraySystem())) {
            throw new BusinessException("喷淋联动开关只能是 0 或 1");
        }
        try {
            LoginUser user = SecurityUtils.currentUser();
            existing.setUpdateUserId(user.getId());
        } catch (BusinessException ignored) {
            // 内部调用（非 Web 请求）没有登录上下文时保留原更新人
        }
        existing.setUpdateTime(new Date());
        if (!updateById(existing)) {
            throw new BusinessException(500, "更新失败");
        }
        EnvironmentMonitorPoint refreshed = getById(existing.getId());
        // 阈值/喷淋配置热更新到 TCP 数据处理句柄的缓存
        environmentDataProcessHandle.refresh(refreshed);
        return refreshed;
    }

    private void validateThresholds(EnvironmentMonitorPoint point) {
        validatePair("预警", point.getWarnLower(), point.getWarnUpper());
        validatePair("报警", point.getAlarmLower(), point.getAlarmUpper());
    }

    private void validatePair(String label, BigDecimal lower, BigDecimal upper) {
        if (lower != null && upper != null && lower.compareTo(upper) > 0) {
            throw new BusinessException(label + "下限不能大于" + label + "上限");
        }
    }
}