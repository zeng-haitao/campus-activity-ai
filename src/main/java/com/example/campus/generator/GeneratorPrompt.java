package com.example.campus.generator;

import com.example.campus.rag.KnowledgeChunk;
import com.example.campus.rag.ScoredChunk;

import java.util.List;

/**
 * 方案生成 Prompt 构建，V1 直接生成、V2 注入检索知识，输出统一约定为 JSON。
 */
public final class GeneratorPrompt {

    private GeneratorPrompt() {
    }

    private static final String JSON_CONTRACT =
            "严格只输出一个 JSON 对象，不要输出 JSON 以外的任何解释或 Markdown 代码块，结构为：\n"
            + "{\"title\":\"方案标题\",\"estimatedBudget\":数字,"
            + "\"sections\":[{\"sectionType\":\"分节名\",\"content\":\"分节内容\"}]}\n"
            + "sections 必须且只能包含以下六个分节，sectionType 依次为："
            + "活动目标、流程安排、物资清单、预算明细、人员分工、风险预案。";

    public static String systemV1() {
        return "你是校园活动策划助手，面向学生干部生成可直接执行的校园活动方案。\n"
                + "只处理校园内的教学、社团、志愿、文体、团日等活动；"
                + "若活动属于商业促销等非校园活动，只回复“无法处理：该活动不在校园活动范围内”。\n"
                + JSON_CONTRACT + "\n"
                + "estimatedBudget 为方案预估总费用，必须不超过用户给定的预算上限。";
    }

    public static String systemV2() {
        return "你是校园活动策划助手，面向学生干部生成可直接执行的校园活动方案。\n"
                + "只处理校园内的教学、社团、志愿、文体、团日等活动；"
                + "若活动属于商业促销等非校园活动，只回复“无法处理：该活动不在校园活动范围内”。\n"
                + "请优先依据下方“参考资料”中的物资价格、预算方法与场地规范编制方案，价格与规范不得与资料冲突。\n"
                + JSON_CONTRACT + "\n"
                + "estimatedBudget 为方案预估总费用，必须不超过用户给定的预算上限；"
                + "预算明细需按物资名称、数量、单价、小计逐项列出。";
    }

    public static String userMessage(GenerationInput input) {
        return "活动参数如下：\n"
                + "活动类型：" + input.getActivityType() + "\n"
                + "活动主题：" + input.getTitle() + "\n"
                + "参与人数：" + input.getParticipantCount() + " 人\n"
                + "活动时长：" + input.getDurationMinutes() + " 分钟\n"
                + "预算上限：" + input.getBudgetLimit() + " 元\n"
                + "活动地点：" + safe(input.getLocation()) + "\n"
                + "特殊要求：" + safe(input.getSpecialRequirement()) + "\n"
                + "请生成完整活动方案。";
    }

    public static String userMessageWithKnowledge(GenerationInput input, List<ScoredChunk> retrieved) {
        StringBuilder builder = new StringBuilder("参考资料：\n");
        for (int i = 0; i < retrieved.size(); i++) {
            KnowledgeChunk chunk = retrieved.get(i).getChunk();
            builder.append("[").append(i + 1).append("] 来源：")
                    .append(chunk.getSource()).append("（").append(chunk.getSection()).append("）\n")
                    .append(chunk.getContent()).append("\n");
        }
        builder.append("\n").append(userMessage(input));
        return builder.toString();
    }

    public static String fixMessage(List<String> errors) {
        return "你上一次输出的方案未通过校验，问题如下，请修正后重新只输出完整 JSON：\n"
                + String.join("\n", errors);
    }

    private static String safe(String value) {
        return value == null || value.trim().isEmpty() ? "无" : value;
    }
}
