package com.example.safety.tcp.handle;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务 4-2/4-3 报警合并缓存：同一设备同一报警类型在 15 分钟窗口内复用同一条报警记录。
 * 当前 demo 环境无 Redis，使用进程内带过期时间的 Map；失效或记录不存在时自动按新报警处理。
 */
@Component
public class AlertMergeStore {
    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    @Value("${app.build.alert-merge-minutes:15}")
    private long mergeMinutes;

    public Integer get(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt < System.currentTimeMillis()) {
            store.remove(key, entry);
            return null;
        }
        return entry.alertId;
    }

    public void put(String key, Integer alertId) {
        if (key == null || alertId == null) {
            return;
        }
        long ttl = Math.max(1, mergeMinutes) * 60_000L;
        store.put(key, new Entry(alertId, System.currentTimeMillis() + ttl));
    }

    public void remove(String key) {
        if (key != null) {
            store.remove(key);
        }
    }

    public void clear() {
        store.clear();
    }

    private record Entry(Integer alertId, long expireAt) {
    }
}