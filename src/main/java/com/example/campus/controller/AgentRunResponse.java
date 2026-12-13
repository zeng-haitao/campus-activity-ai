package com.example.campus.controller;

import com.example.campus.agent.runtime.AgentRun;
import com.example.campus.agent.runtime.AgentStepRecord;
import com.example.campus.agent.runtime.PendingToolCall;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 运行状态的对外响应，只暴露可查看字段，不含完整上下文。
 */
public class AgentRunResponse {

    private final String runId;

    private final String goal;

    private final String status;

    private final int stepCount;

    private final String finalAnswer;

    private final String errorReason;

    private final long elapsedMs;

    private final Map<String, Object> pending;

    private final List<AgentStepRecord> stepRecords;

    public AgentRunResponse(AgentRun run) {
        this.runId = run.getRunId();
        this.goal = run.getGoal();
        this.status = run.getStatus().name();
        this.stepCount = run.getStepCount();
        this.finalAnswer = run.getFinalAnswer();
        this.errorReason = run.getErrorReason();
        this.elapsedMs = (run.getEndMs() == 0L ? System.currentTimeMillis() : run.getEndMs())
                - run.getStartMs();
        this.pending = toPending(run.getPending());
        this.stepRecords = new ArrayList<>(run.getStepRecords());
    }

    private Map<String, Object> toPending(PendingToolCall pendingCall) {
        if (pendingCall == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("toolName", pendingCall.getToolName());
        map.put("args", pendingCall.getArgs());
        return map;
    }

    public String getRunId() {
        return runId;
    }

    public String getGoal() {
        return goal;
    }

    public String getStatus() {
        return status;
    }

    public int getStepCount() {
        return stepCount;
    }

    public String getFinalAnswer() {
        return finalAnswer;
    }

    public String getErrorReason() {
        return errorReason;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public Map<String, Object> getPending() {
        return pending;
    }

    public List<AgentStepRecord> getStepRecords() {
        return stepRecords;
    }
}
