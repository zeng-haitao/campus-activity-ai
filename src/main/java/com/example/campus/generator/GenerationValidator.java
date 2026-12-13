package com.example.campus.generator;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 生成结果程序校验：必填分节完整性与预算合规，由代码强制执行。
 */
@Component
public class GenerationValidator {

    public List<String> validate(GeneratedPlan plan, GenerationInput input,
                                 List<String> requiredSections) {
        List<String> errors = new ArrayList<>();
        if (plan == null) {
            errors.add("生成方案为空");
            return errors;
        }
        if (isBlank(plan.getTitle())) {
            errors.add("方案标题为空");
        }
        if (plan.getEstimatedBudget() == null) {
            errors.add("缺少预估预算字段 estimatedBudget");
        } else if (plan.getEstimatedBudget().compareTo(input.getBudgetLimit()) > 0) {
            errors.add("预估预算 " + plan.getEstimatedBudget().toPlainString()
                    + " 元超过预算上限 " + input.getBudgetLimit().toPlainString() + " 元");
        }

        Map<String, String> sectionMap = new LinkedHashMap<>();
        for (GeneratedSection section : plan.getSections()) {
            if (section.getSectionType() != null) {
                sectionMap.put(section.getSectionType(), section.getContent());
            }
        }
        for (String required : requiredSections) {
            String content = sectionMap.get(required);
            if (content == null || content.trim().isEmpty()) {
                errors.add("缺少必填分节或分节内容为空：" + required);
            }
        }
        return errors;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
