package com.example.campus.integration;

import com.example.campus.generator.GenerationInput;
import com.example.campus.generator.GenerationResult;

import java.time.LocalDateTime;

/**
 * 一次集成生成任务的完整运行状态，按任务编号隔离。
 */
public class GenerationTask {

    private final String taskId;

    private final GenerationInput input;

    private final String version;

    private volatile GenerationTaskStatus status;

    private GenerationResult generationResult;

    private Long persistedPlanId;

    private String errorMessage;

    private volatile boolean cancelRequested;

    private final LocalDateTime createdAt;

    private LocalDateTime finishedAt;

    public GenerationTask(String taskId, GenerationInput input, String version) {
        this.taskId = taskId;
        this.input = input;
        this.version = version;
        this.status = GenerationTaskStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public String getTaskId() {
        return taskId;
    }

    public GenerationInput getInput() {
        return input;
    }

    public String getVersion() {
        return version;
    }

    public GenerationTaskStatus getStatus() {
        return status;
    }

    public void setStatus(GenerationTaskStatus status) {
        this.status = status;
    }

    public GenerationResult getGenerationResult() {
        return generationResult;
    }

    public void setGenerationResult(GenerationResult generationResult) {
        this.generationResult = generationResult;
    }

    public Long getPersistedPlanId() {
        return persistedPlanId;
    }

    public void setPersistedPlanId(Long persistedPlanId) {
        this.persistedPlanId = persistedPlanId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public boolean isCancelRequested() {
        return cancelRequested;
    }

    public void requestCancel() {
        this.cancelRequested = true;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
