package com.example.campus.ai;

/**
 * OpenAI 兼容的工具定义。
 */
public class ToolDefinition {

    private String type = "function";

    private FunctionDef function;

    public ToolDefinition() {
    }

    public ToolDefinition(FunctionDef function) {
        this.function = function;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public FunctionDef getFunction() {
        return function;
    }

    public void setFunction(FunctionDef function) {
        this.function = function;
    }
}
