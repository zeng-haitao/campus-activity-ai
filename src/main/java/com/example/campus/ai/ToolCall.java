package com.example.campus.ai;

/**
 * 模型返回的一次工具调用。
 */
public class ToolCall {

    private String id;

    private String type = "function";

    private FunctionCall function;

    public ToolCall() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public FunctionCall getFunction() {
        return function;
    }

    public void setFunction(FunctionCall function) {
        this.function = function;
    }
}
