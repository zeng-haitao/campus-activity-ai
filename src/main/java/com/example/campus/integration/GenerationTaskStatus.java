package com.example.campus.integration;

/**
 * 集成生成任务状态：等待、处理中、成功、失败、取消。
 */
public enum GenerationTaskStatus {
    PENDING,
    PROCESSING,
    SUCCESS,
    FAILED,
    CANCELLED
}
