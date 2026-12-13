package com.example.campus.agent.runtime;

/**
 * 单步执行记录，用于可观测性与日志。
 */
public class AgentStepRecord {

    private final int step;

    private final String kind;

    private final String toolName;

    private final String argsSummary;

    private final String resultSummary;

    private final String error;

    private final long elapsedMs;

    public AgentStepRecord(int step, String kind, String toolName, String argsSummary,
                           String resultSummary, String error, long elapsedMs) {
        this.step = step;
        this.kind = kind;
        this.toolName = toolName;
        this.argsSummary = argsSummary;
        this.resultSummary = resultSummary;
        this.error = error;
        this.elapsedMs = elapsedMs;
    }

    public int getStep() {
        return step;
    }

    public String getKind() {
        return kind;
    }

    public String getToolName() {
        return toolName;
    }

    public String getArgsSummary() {
        return argsSummary;
    }

    public String getResultSummary() {
        return resultSummary;
    }

    public String getError() {
        return error;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }
}
