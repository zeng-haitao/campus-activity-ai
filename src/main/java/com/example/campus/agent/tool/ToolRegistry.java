package com.example.campus.agent.tool;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具注册表：维护允许调用的工具白名单，执行前检查工具名称。
 */
@Component
public class ToolRegistry {

    private final Map<String, Tool> tools = new LinkedHashMap<>();

    public ToolRegistry(List<Tool> toolBeans) {
        for (Tool tool : toolBeans) {
            tools.put(tool.name(), tool);
        }
    }

    public List<Tool> list() {
        return new java.util.ArrayList<>(tools.values());
    }

    public Tool find(String name) {
        return tools.get(name);
    }

    /**
     * 分发工具调用：工具名不在白名单时直接拒绝，不执行任何函数。
     */
    public ToolResult dispatch(String name, Map<String, Object> args) {
        Tool tool = tools.get(name);
        if (tool == null) {
            return ToolResult.fail("未授权或不存在的工具：" + name);
        }
        try {
            return tool.execute(args);
        } catch (IllegalArgumentException ex) {
            return ToolResult.fail(ex.getMessage());
        } catch (Exception ex) {
            return ToolResult.fail("工具执行异常：" + ex.getMessage());
        }
    }
}
