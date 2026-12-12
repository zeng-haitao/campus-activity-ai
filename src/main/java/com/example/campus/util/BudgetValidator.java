package com.example.campus.util;

import java.math.BigDecimal;

/**
 * 预算校验工具类（人工在 AI 初稿基础上修正：补 package、异常消息带数值）。
 */
public final class BudgetValidator {

    private BudgetValidator() {
    }

    public static void validate(BigDecimal budgetLimit, BigDecimal estimatedCost) {
        if (budgetLimit == null) {
            throw new IllegalArgumentException("预算上限不能为空");
        }
        if (estimatedCost == null) {
            throw new IllegalArgumentException("预估费用不能为空");
        }
        if (budgetLimit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("预算上限必须大于等于0，实际为: " + budgetLimit);
        }
        if (estimatedCost.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("预估费用必须大于0，实际为: " + estimatedCost);
        }
        if (estimatedCost.compareTo(budgetLimit) > 0) {
            throw new IllegalArgumentException(
                    "预估费用不能超过预算上限，预估: " + estimatedCost + "，预算: " + budgetLimit);
        }
    }
}
