package com.example.safety.common;

/** 任务 4 查询参数兼容：assetId 在任务书中以字符串传递，这里安全转换为整数。 */
public final class BuildParamUtils {
    private BuildParamUtils() {
    }

    public static Integer parseAssetId(String assetId) {
        if (assetId == null || assetId.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(assetId.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}