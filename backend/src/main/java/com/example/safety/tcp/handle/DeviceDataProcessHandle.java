package com.example.safety.tcp.handle;

import com.example.safety.aicameraserver.UpdateOperationEnum;
import com.example.safety.dto.DeviceReportDTO;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务 4-2/4-3 特定设备数据处理抽象类。
 * dataMap 保存设备对接码（platformEqCode）到设备基础信息的映射，供 TCP 上报快速匹配。
 */
public abstract class DeviceDataProcessHandle<T> {
    protected final Map<String, T> dataMap = new ConcurrentHashMap<>();

    /** 初始化/重载设备映射（子类使用 ApplicationReadyEvent，确保种子数据已写入）。 */
    public abstract void init();

    /**
     * 处理设备上报数据。
     * 说明：任务书模板在抽象方法上标注 @Async，但该注解会通过代理作用于子类实现，导致 TCP 已返回成功
     * 而数据/报警尚未落库的查询竞态；这里采用同步落库，保证“TCP 响应成功即数据可查”，
     * 线程池 Bean（DataProcessTaskExecutor）保留供后续耗时扩展（如 AI 预测异步化）使用。
     */
    public abstract void processData(DeviceReportDTO data);

    public void update(T data, String key, UpdateOperationEnum operationEnum) {
        if (key == null || key.isBlank()) {
            return;
        }
        if (operationEnum == UpdateOperationEnum.DELETE) {
            dataMap.remove(key);
        } else if (data != null) {
            dataMap.put(key, data);
        }
    }

    public boolean contains(String key) {
        return key != null && dataMap.containsKey(key);
    }

    public T get(String key) {
        return key == null ? null : dataMap.get(key);
    }

    public int size() {
        return dataMap.size();
    }
}