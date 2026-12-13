package com.example.campus.ai;

/**
 * 模型返回的函数调用请求（名称与 JSON 字符串参数）。
 */
public class FunctionCall {

    private String name;

    private String arguments;

    public FunctionCall() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getArguments() {
        return arguments;
    }

    public void setArguments(String arguments) {
        this.arguments = arguments;
    }
}
