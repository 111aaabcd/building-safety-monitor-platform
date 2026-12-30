package com.example.safety.service;

import com.example.safety.entity.DeviceType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 任务 4 设备类型解析：优先按种子 type_code 识别，找不到时回退到类型名称或种子 ID。
 */
@Component
@RequiredArgsConstructor
public class BuildTypeResolver {
    public static final String TOWER_CODE = "TYPE-TOWER";
    public static final String ELEVATOR_CODE = "TYPE-HOIST";
    public static final String FORMWORK_CODE = "TYPE-FORMWORK";
    public static final String PIT_CODE = "TYPE-PIT";
    public static final String SPRINKLER_CODE = "TYPE-SPRINKLER";

    private final DeviceTypeService deviceTypeService;

    public Long sprinklerTypeId() {
        return resolve(SPRINKLER_CODE, "喷淋", 9L);
    }

    public boolean isSprinkler(Long typeId) {
        return matches(typeId, SPRINKLER_CODE, "喷淋");
    }

    public Long towerTypeId() {
        return resolve(TOWER_CODE, "塔吊", 3L);
    }

    public Long elevatorTypeId() {
        return resolve(ELEVATOR_CODE, "升降机", 4L);
    }

    public Long formworkTypeId() {
        return resolve(FORMWORK_CODE, "高支模", 6L);
    }

    public Long pitTypeId() {
        return resolve(PIT_CODE, "深基坑", 5L);
    }

    public boolean isTower(Long typeId) {
        return matches(typeId, TOWER_CODE, "塔吊");
    }

    public boolean isElevator(Long typeId) {
        return matches(typeId, ELEVATOR_CODE, "升降机");
    }

    private Long resolve(String code, String nameKeyword, Long fallbackId) {
        for (DeviceType type : deviceTypeService.listOrdered()) {
            if (matches(type, code, nameKeyword)) {
                return type.getId();
            }
        }
        return fallbackId;
    }

    private boolean matches(Long typeId, String code, String nameKeyword) {
        if (typeId == null) {
            return false;
        }
        DeviceType type = deviceTypeService.getById(typeId);
        return type != null && matches(type, code, nameKeyword);
    }

    private boolean matches(DeviceType type, String code, String nameKeyword) {
        if (type == null) {
            return false;
        }
        if (type.getTypeCode() != null && type.getTypeCode().equalsIgnoreCase(code)) {
            return true;
        }
        return type.getName() != null && type.getName().contains(nameKeyword);
    }
}