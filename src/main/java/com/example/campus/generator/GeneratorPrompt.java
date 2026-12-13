package com.example.campus.generator;

/**
 * 方案生成 Prompt 构建（初版 V1），输出统一约定为 JSON。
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

    private static String safe(String value) {
        return value == null || value.trim().isEmpty() ? "无" : value;
    }
}
