package com.example.campus.generator;

import com.example.campus.ai.LlmCallException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * 模型输出解析：容错提取 JSON 并解析为结构化方案，同时识别范围拒绝。
 */
@Component
public class PlanOutputParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public boolean isRefusal(String raw) {
        return raw != null
                && (raw.contains("无法处理") || raw.contains("不在校园活动范围"));
    }

    public GeneratedPlan parse(String raw) {
        String json = extractJson(raw);
        try {
            GeneratedPlan plan = objectMapper.readValue(json, GeneratedPlan.class);
            if (plan == null) {
                throw new LlmCallException("方案解析结果为空", null);
            }
            return plan;
        } catch (LlmCallException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmCallException("方案 JSON 解析失败：" + ex.getMessage(), ex);
        }
    }

    private String extractJson(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new LlmCallException("模型输出为空", null);
        }
        String text = raw.trim().replace("```json", "").replace("```", "").trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new LlmCallException("模型输出中未找到有效 JSON", null);
        }
        return text.substring(start, end + 1);
    }
}
