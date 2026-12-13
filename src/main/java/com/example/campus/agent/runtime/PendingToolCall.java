package com.example.campus.agent.runtime;

import java.util.Map;

/**
 * 等待用户确认的工具调用。
 */
public class PendingToolCall {

    private final String toolCallId;

    private final String toolName;

    private final Map<String, Object> args;

    public PendingToolCall(String toolCallId, String toolName, Map<String, Object> args) {
        this.toolCallId = toolCallId;
        this.toolName = toolName;
        this.args = args;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArgs() {
        return args;
    }
}
