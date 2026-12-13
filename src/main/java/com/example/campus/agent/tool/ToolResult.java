package com.example.campus.agent.tool;

/**
 * 工具执行结果，统一封装成功数据与错误信息。
 */
public class ToolResult {

    private final boolean success;

    private final Object data;

    private final String error;

    private ToolResult(boolean success, Object data, String error) {
        this.success = success;
        this.data = data;
        this.error = error;
    }

    public static ToolResult ok(Object data) {
        return new ToolResult(true, data, null);
    }

    public static ToolResult fail(String error) {
        return new ToolResult(false, null, error);
    }

    public boolean isSuccess() {
        return success;
    }

    public Object getData() {
        return data;
    }

    public String getError() {
        return error;
    }
}
