package com.example.safety.common;

import lombok.Data;

/**
 * 分页查询公共入参：兼容 pageNum/pageSize、page/size、current/size 三种常见命名，
 * 这样 Apifox 或前端沿用任一约定都能正常分页。
 */
@Data
public class PageEntity {
    private Integer pageNum;
    private Integer pageSize;
    private Integer page;
    private Integer current;
    private Integer size;

    public int resolvePageNum() {
        Integer value = firstNonNull(page, pageNum, current);
        return value == null || value < 1 ? 1 : value;
    }

    public int resolvePageSize() {
        Integer value = firstNonNull(size, pageSize);
        if (value == null || value < 1) {
            return 10;
        }
        return Math.min(value, 200);
    }

    private Integer firstNonNull(Integer... values) {
        for (Integer value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}