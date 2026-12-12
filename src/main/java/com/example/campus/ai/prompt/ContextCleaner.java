package com.example.campus.ai.prompt;

import java.util.LinkedHashSet;

/**
 * 上下文精简工具：去除空行、重复行与纯符号的无关内容。
 */
public final class ContextCleaner {

    private ContextCleaner() {
    }

    public static String trim(String input) {
        if (input == null) {
            return "";
        }
        LinkedHashSet<String> kept = new LinkedHashSet<>();
        for (String line : input.split("\n")) {
            String text = line.trim();
            if (text.isEmpty()) {
                continue;
            }
            if (text.matches("^[\\W_]+$")) {
                continue;
            }
            kept.add(text);
        }
        return String.join("\n", kept);
    }
}
