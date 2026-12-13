package com.example.campus.agent.tool;

import java.util.List;

/**
 * 工具参数定义，即参数 Schema 的一个字段。
 */
public class ToolParameter {

    private final String name;

    private final String type;

    private final String description;

    private final boolean required;

    private final List<String> enumValues;

    public ToolParameter(String name, String type, String description,
                         boolean required, List<String> enumValues) {
        this.name = name;
        this.type = type;
        this.description = description;
        this.required = required;
        this.enumValues = enumValues;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public boolean isRequired() {
        return required;
    }

    public List<String> getEnumValues() {
        return enumValues;
    }
}
