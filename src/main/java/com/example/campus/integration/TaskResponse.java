package com.example.campus.integration;

import com.example.campus.generator.GenerationResult;

import java.time.LocalDateTime;

/**
 * 集成任务对外响应，只暴露可查看字段，生成结果含可预览编辑的方案。
 */
public class TaskResponse {

    private String taskId;
    private String status;
    private String version;
    private Long persistedPlanId;
    private String errorMessage;
    private boolean cancelRequested;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;
    private GenerationResult result;

    public static TaskResponse from(GenerationTask task) {
        TaskResponse response = new TaskResponse();
        response.taskId = task.getTaskId();
        response.status = task.getStatus().name();
        response.version = task.getVersion();
        response.persistedPlanId = task.getPersistedPlanId();
        response.errorMessage = task.getErrorMessage();
        response.cancelRequested = task.isCancelRequested();
        response.createdAt = task.getCreatedAt();
        response.finishedAt = task.getFinishedAt();
        response.result = task.getGenerationResult();
        return response;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getStatus() {
        return status;
    }

    public String getVersion() {
        return version;
    }

    public Long getPersistedPlanId() {
        return persistedPlanId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean isCancelRequested() {
        return cancelRequested;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public GenerationResult getResult() {
        return result;
    }
}
