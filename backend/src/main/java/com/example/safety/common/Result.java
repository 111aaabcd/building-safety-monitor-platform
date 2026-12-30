package com.example.safety.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 兼容任务书模板的 Result 返回结构：{code, msg, message, data, timestamp}。
 * msg 与 message 同值，方便按模板字段 msg 或按项目原有字段 message 读取。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {
    private int code;
    private String msg;
    private T data;
    private LocalDateTime timestamp;

    public String getMessage() {
        return msg;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data, LocalDateTime.now());
    }

    public static <T> Result<T> ok(String msg, T data) {
        return new Result<>(200, msg, data, LocalDateTime.now());
    }

    public static Result<Void> ok() {
        return new Result<>(200, "success", null, LocalDateTime.now());
    }

    public static <T> Result<T> error(int code, String msg) {
        return new Result<>(code, msg, null, LocalDateTime.now());
    }
}