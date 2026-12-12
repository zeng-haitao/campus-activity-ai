package com.example.campus.ai;

/**
 * 模型调用失败异常。
 */
public class LlmCallException extends RuntimeException {

    public LlmCallException(String message, Throwable cause) {
        super(message, cause);
    }
}
