package com.example.campus.agent.tool;

import java.util.List;
import java.util.Map;

/**
 * 可被 Agent 调用的工具接口。
 */
public interface Tool {

    /**
     * 工具名称，模型据此发起调用。
     */
    String name();

    /**
     * 工具用途说明，提供给模型。
     */
    String description();

    /**
     * 参数 Schema 列表。
     */
    List<ToolParameter> parameters();

    /**
     * 是否需要用户确认后才能执行。
     */
    boolean requiresConfirmation();

    /**
     * 执行工具，args 为模型传入的参数。
     */
    ToolResult execute(Map<String, Object> args);
}
