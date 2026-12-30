package com.example.safety.aicameraserver;

/**
 * 摄像头直播流处理异常：超过最大重试次数、缺少拉流组件或直播流不可用时抛出。
 */
public class CameraException extends RuntimeException {
    public CameraException(String message) {
        super(message);
    }

    public CameraException(String message, Throwable cause) {
        super(message, cause);
    }
}