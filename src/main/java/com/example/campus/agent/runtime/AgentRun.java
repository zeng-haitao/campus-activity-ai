package com.example.campus.agent.runtime;

import com.example.campus.ai.ChatRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * 一次 Agent 运行的完整状态，承载上下文、记录与停止/确认控制。
 */
public class AgentRun {

    private final String runId;

    private final String goal;

    private final int maxSteps;

    private final long startMs;

    private final List<ChatRequest.Message> messages = new ArrayList<>();

    private final List<AgentStepRecord> stepRecords = new ArrayList<>();

    private volatile AgentStatus status = AgentStatus.RUNNING;

    private volatile int stepCount;

    private volatile String finalAnswer;

    private volatile String errorReason;

    private volatile long endMs;

    private volatile boolean cancelRequested;

    // 确认门：null 表示等待，true 同意，false 拒绝
    private volatile Boolean confirmation;

    private volatile PendingToolCall pending;

    public AgentRun(String runId, String goal, int maxSteps, long startMs) {
        this.runId = runId;
        this.goal = goal;
        this.maxSteps = maxSteps;
        this.startMs = startMs;
    }

    public String getRunId() {
        return runId;
    }

    public String getGoal() {
        return goal;
    }

    public int getMaxSteps() {
        return maxSteps;
    }

    public long getStartMs() {
        return startMs;
    }

    public List<ChatRequest.Message> getMessages() {
        return messages;
    }

    public List<AgentStepRecord> getStepRecords() {
        return stepRecords;
    }

    public AgentStatus getStatus() {
        return status;
    }

    public void setStatus(AgentStatus status) {
        this.status = status;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }

    public String getFinalAnswer() {
        return finalAnswer;
    }

    public void setFinalAnswer(String finalAnswer) {
        this.finalAnswer = finalAnswer;
    }

    public String getErrorReason() {
        return errorReason;
    }

    public void setErrorReason(String errorReason) {
        this.errorReason = errorReason;
    }

    public long getEndMs() {
        return endMs;
    }

    public void setEndMs(long endMs) {
        this.endMs = endMs;
    }

    public boolean isCancelRequested() {
        return cancelRequested;
    }

    public void requestCancel() {
        this.cancelRequested = true;
    }

    public Boolean getConfirmation() {
        return confirmation;
    }

    public void setConfirmation(Boolean confirmation) {
        this.confirmation = confirmation;
    }

    public PendingToolCall getPending() {
        return pending;
    }

    public void setPending(PendingToolCall pending) {
        this.pending = pending;
    }
}
