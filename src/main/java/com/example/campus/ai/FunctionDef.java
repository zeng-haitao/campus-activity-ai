package com.example.campus.ai;

import java.util.Map;

/**
 * OpenAI 工具中的函数定义。
 */
public class FunctionDef {

    private String name;

    private String description;

    private Map<String, Object> parameters;

    public FunctionDef() {
    }

    public FunctionDef(String name, String description, Map<String, Object> parameters) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters;
    }
}
