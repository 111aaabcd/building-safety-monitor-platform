package com.example.safety.common;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务 4 报警统计辅助：统一每日报警 Map 的 key（兼容 H2 小写别名）与类型分组。
 */
public final class BuildAlertUtils {
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private BuildAlertUtils() {
    }

    public static Date todayStart() {
        return Date.from(LocalDate.now().atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
    }

    public static List<Map<String, Object>> normalizeDaily(List<Map<String, Object>> raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        for (Map<String, Object> row : raw) {
            if (row == null) {
                continue;
            }
            Object dateVal = getIgnoreCase(row, "alarmDate");
            Object countVal = getIgnoreCase(row, "alarmCount");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("alarmDate", formatDate(dateVal));
            item.put("alarmCount", countVal == null ? 0L : ((Number) countVal).longValue());
            result.add(item);
        }
        return result;
    }

    public static List<Map<String, Object>> groupByContent(List<com.example.safety.entity.build.MonitorPointAlert> alerts) {
        Map<String, Long> counts = new LinkedHashMap<>();
        if (alerts != null) {
            for (com.example.safety.entity.build.MonitorPointAlert alert : alerts) {
                String content = alert.getContent() == null ? "未知类型" : alert.getContent();
                counts.merge(content, 1L, Long::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        counts.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Long>>comparingLong(e -> e.getValue()).reversed())
                .forEach(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("alarmType", e.getKey());
                    item.put("count", e.getValue());
                    result.add(item);
                });
        return result;
    }

    private static Object getIgnoreCase(Map<String, Object> row, String key) {
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String formatDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate().format(DAY_FMT);
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate().format(DAY_FMT);
        }
        if (value instanceof LocalDate localDate) {
            return localDate.format(DAY_FMT);
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toLocalDate().format(DAY_FMT);
        }
        if (value instanceof Date date) {
            return new SimpleDateFormat("yyyy-MM-dd").format(date);
        }
        String text = String.valueOf(value);
        return text.length() > 10 ? text.substring(0, 10) : text;
    }
}