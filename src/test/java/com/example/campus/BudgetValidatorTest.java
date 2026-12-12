package com.example.campus;

import com.example.campus.util.BudgetValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * BudgetValidator 单元测试，覆盖正常与各异常分支。
 */
class BudgetValidatorTest {

    @Test
    void normalCaseShouldPass() {
        assertDoesNotThrow(() ->
                BudgetValidator.validate(new BigDecimal("200.00"), new BigDecimal("150.00")));
    }

    @Test
    void equalCostShouldPass() {
        assertDoesNotThrow(() ->
                BudgetValidator.validate(new BigDecimal("200.00"), new BigDecimal("200.00")));
    }

    @Test
    void nullBudgetShouldThrow() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> BudgetValidator.validate(null, new BigDecimal("100")));
        assertEquals("预算上限不能为空", ex.getMessage());
    }

    @Test
    void nullCostShouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> BudgetValidator.validate(new BigDecimal("100"), null));
    }

    @Test
    void negativeBudgetShouldThrow() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> BudgetValidator.validate(new BigDecimal("-1"), new BigDecimal("10")));
        assertEquals(true, ex.getMessage().contains("预算上限必须大于等于0"));
    }

    @Test
    void zeroCostShouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> BudgetValidator.validate(new BigDecimal("100"), BigDecimal.ZERO));
    }

    @Test
    void overBudgetShouldThrow() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> BudgetValidator.validate(new BigDecimal("100"), new BigDecimal("120")));
        assertEquals(true, ex.getMessage().contains("不能超过预算上限"));
    }
}
