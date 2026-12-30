package com.example.safety.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 将 MyBatis-Plus Page 转换为任务书约定的 BPage（保留 records/total/current/size/pages，并补充 pageNum/pageSize）。
 */
public final class PageUtil {
    private PageUtil() {
    }

    public static <T> BPage<T> toBPage(Page<T> page) {
        BPage<T> result = new BPage<>(page.getCurrent(), page.getSize());
        result.setRecords(page.getRecords());
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        return result;
    }
}