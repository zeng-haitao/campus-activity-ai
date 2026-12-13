package com.example.campus;

import com.example.campus.ai.LlmCallException;
import com.example.campus.generator.GeneratedPlan;
import com.example.campus.generator.GeneratedSection;
import com.example.campus.generator.GenerationInput;
import com.example.campus.generator.GenerationValidator;
import com.example.campus.generator.PlanOutputParser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 输出解析与程序校验的单元测试，不依赖模型与网络。
 */
class GeneratorUnitTest {

    private final PlanOutputParser parser = new PlanOutputParser();
    private final GenerationValidator validator = new GenerationValidator();
    private final List<String> required = Arrays.asList(
            "活动目标", "流程安排", "物资清单", "预算明细", "人员分工", "风险预案");

    private static final String SAMPLE_JSON =
            "{\"title\":\"诚信考试主题班会\",\"estimatedBudget\":150.0,"
                    + "\"sections\":["
                    + "{\"sectionType\":\"活动目标\",\"content\":\"目标内容\"},"
                    + "{\"sectionType\":\"流程安排\",\"content\":\"流程内容\"},"
                    + "{\"sectionType\":\"物资清单\",\"content\":\"物资内容\"},"
                    + "{\"sectionType\":\"预算明细\",\"content\":\"预算内容\"},"
                    + "{\"sectionType\":\"人员分工\",\"content\":\"分工内容\"},"
                    + "{\"sectionType\":\"风险预案\",\"content\":\"预案内容\"}]}";

    @Test
    void parse_plainJson() {
        GeneratedPlan plan = parser.parse(SAMPLE_JSON);
        assertEquals("诚信考试主题班会", plan.getTitle());
        assertEquals(6, plan.getSections().size());
        assertEquals(0, new BigDecimal("150.0").compareTo(plan.getEstimatedBudget()));
    }

    @Test
    void parse_jsonInsideMarkdownFence() {
        String fenced = "```json\n" + SAMPLE_JSON + "\n```";
        GeneratedPlan plan = parser.parse(fenced);
        assertEquals(6, plan.getSections().size());
    }

    @Test
    void parse_withSurroundingText() {
        String noisy = "好的，方案如下：\n" + SAMPLE_JSON + "\n以上请查收。";
        GeneratedPlan plan = parser.parse(noisy);
        assertEquals("诚信考试主题班会", plan.getTitle());
    }

    @Test
    void parse_noJson_throws() {
        assertThrows(LlmCallException.class, () -> parser.parse("今天天气不错"));
    }

    @Test
    void parse_empty_throws() {
        assertThrows(LlmCallException.class, () -> parser.parse("   "));
    }

    @Test
    void refusal_isRecognized() {
        assertTrue(parser.isRefusal("无法处理：该活动不在校园活动范围内"));
        assertFalse(parser.isRefusal(SAMPLE_JSON));
    }

    @Test
    void validate_completePlan_passes() {
        GeneratedPlan plan = parser.parse(SAMPLE_JSON);
        GenerationInput input = buildInput(new BigDecimal("200"));
        assertTrue(validator.validate(plan, input, required).isEmpty());
    }

    @Test
    void validate_overBudget_reportsError() {
        GeneratedPlan plan = parser.parse(SAMPLE_JSON.replace("150.0", "260.0"));
        GenerationInput input = buildInput(new BigDecimal("200"));
        List<String> errors = validator.validate(plan, input, required);
        assertTrue(errors.stream().anyMatch(e -> e.contains("超过预算上限")));
    }

    @Test
    void validate_missingSection_reportsError() {
        GeneratedPlan plan = new GeneratedPlan();
        plan.setTitle("方案");
        plan.setEstimatedBudget(new BigDecimal("100"));
        plan.getSections().add(new GeneratedSection("活动目标", "内容"));
        GenerationInput input = buildInput(new BigDecimal("200"));
        List<String> errors = validator.validate(plan, input, required);
        assertEquals(5, errors.size());
    }

    private GenerationInput buildInput(BigDecimal budget) {
        GenerationInput input = new GenerationInput();
        input.setActivityType("主题班会");
        input.setTitle("诚信考试主题班会");
        input.setParticipantCount(45);
        input.setDurationMinutes(45);
        input.setBudgetLimit(budget);
        input.setLocation("教学楼A301");
        return input;
    }
}
