package com.example.safety.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 任务 3-1 使用的分页返回对象，保留 MyBatis-Plus Page 的 records/total/current/size/pages，
 * 同时补充 pageNum/pageSize 别名，便于与任务书中的 BPage 约定对齐。
 */
public class BPage<T> extends Page<T> {
    public BPage() {
        super();
    }

    public BPage(long current, long size) {
        super(current, size);
    }

    public long getPageNum() {
        return getCurrent();
    }

    public long getPageSize() {
        return getSize();
    }
}