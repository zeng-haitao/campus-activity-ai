package com.example.campus.agent;

import com.example.campus.ai.FunctionDef;
import com.example.campus.ai.ToolDefinition;
import com.example.campus.agent.tool.Tool;
import com.example.campus.agent.tool.ToolParameter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 将内部工具定义转换为 OpenAI 兼容的工具 Schema。
 */
public final class ToolSchemas {

    private ToolSchemas() {
    }

    public static List<ToolDefinition> build(List<Tool> tools) {
        List<ToolDefinition> result = new ArrayList<>();
        for (Tool tool : tools) {
            result.add(buildOne(tool));
        }
        return result;
    }

    private static ToolDefinition buildOne(Tool tool) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");

        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();
        for (ToolParameter parameter : tool.parameters()) {
            Map<String, Object> prop = new LinkedHashMap<>();
            prop.put("type", parameter.getType());
            prop.put("description", parameter.getDescription());
            if (parameter.getEnumValues() != null && !parameter.getEnumValues().isEmpty()) {
                prop.put("enum", parameter.getEnumValues());
            }
            properties.put(parameter.getName(), prop);
            if (parameter.isRequired()) {
                required.add(parameter.getName());
            }
        }
        schema.put("properties", properties);
        schema.put("required", required);

        FunctionDef function = new FunctionDef(tool.name(), tool.description(), schema);
        return new ToolDefinition(function);
    }
}
