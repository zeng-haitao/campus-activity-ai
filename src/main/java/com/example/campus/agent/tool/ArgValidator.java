package com.example.campus.agent.tool;

import java.util.Map;
import java.util.Set;

/**
 * 工具参数提取与校验，校验失败抛出 IllegalArgumentException。
 */
public final class ArgValidator {

    private ArgValidator() {
    }

    public static String requireString(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null || value.toString().trim().isEmpty()) {
            throw new IllegalArgumentException("缺少必填参数：" + key);
        }
        return value.toString().trim();
    }

    public static String optionalString(Map<String, Object> args, String key, String fallback) {
        Object value = args.get(key);
        if (value == null || value.toString().trim().isEmpty()) {
            return fallback;
        }
        return value.toString().trim();
    }

    public static String requireEnum(Map<String, Object> args, String key, Set<String> allowed) {
        String value = requireString(args, key);
        if (!allowed.contains(value)) {
            throw new IllegalArgumentException(
                    "参数 " + key + " 取值非法，允许：" + allowed);
        }
        return value;
    }

    public static String optionalEnum(Map<String, Object> args, String key, Set<String> allowed) {
        Object value = args.get(key);
        if (value == null || value.toString().trim().isEmpty()) {
            return null;
        }
        String text = value.toString().trim();
        if (!allowed.contains(text)) {
            throw new IllegalArgumentException(
                    "参数 " + key + " 取值非法，允许：" + allowed);
        }
        return text;
    }
}
