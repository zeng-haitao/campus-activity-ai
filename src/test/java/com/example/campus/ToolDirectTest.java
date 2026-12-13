package com.example.campus;

import com.example.campus.agent.tool.ToolRegistry;
import com.example.campus.agent.tool.ToolResult;
import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanStatus;
import com.example.campus.repository.AgentNoteRepository;
import com.example.campus.repository.PlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工具层直接测试：在接入 Agent 前验证正确参数与错误参数。
 */
@SpringBootTest
class ToolDirectTest {

    @Autowired
    private ToolRegistry registry;

    @Autowired
    private AgentNoteRepository noteRepository;

    @Autowired
    private PlanRepository planRepository;

    /**
     * 每个测试前重建确定的样例方案，避免全量测试时数据累积造成隔离问题。
     */
    @BeforeEach
    void resetSamplePlans() {
        planRepository.deleteAll();
        planRepository.save(buildPlan("主题班会", "诚信考试主题班会", 45, 45,
                new BigDecimal("200.00"), "教学楼A301", PlanStatus.CONFIRMED));
        planRepository.save(buildPlan("社团活动", "社团招新嘉年华", 200, 180,
                new BigDecimal("1500.00"), "学生活动中心广场", PlanStatus.DRAFT));
    }

    private Plan buildPlan(String type, String title, int participants, int duration,
                           BigDecimal budget, String location, PlanStatus status) {
        Plan plan = new Plan();
        plan.setActivityType(type);
        plan.setTitle(title);
        plan.setParticipantCount(participants);
        plan.setDurationMinutes(duration);
        plan.setBudgetLimit(budget);
        plan.setLocation(location);
        plan.setStatus(status);
        return plan;
    }

    @Test
    void listPlans_returnsSampleRows() {
        ToolResult result = registry.dispatch("list_plans", Collections.emptyMap());
        assertTrue(result.isSuccess());
        List<?> rows = (List<?>) result.getData();
        assertEquals(2, rows.size());
    }

    @Test
    void statistics_countAndTotalBudget() {
        Map<String, Object> countArgs = new HashMap<>();
        countArgs.put("metric", "COUNT");
        ToolResult count = registry.dispatch("get_statistics", countArgs);
        assertTrue(count.isSuccess());
        assertEquals("2", ((Map<?, ?>) count.getData()).get("value").toString());

        Map<String, Object> budgetArgs = new HashMap<>();
        budgetArgs.put("metric", "TOTAL_BUDGET");
        ToolResult budget = registry.dispatch("get_statistics", budgetArgs);
        assertTrue(budget.isSuccess());
        assertEquals("1700.00", ((Map<?, ?>) budget.getData()).get("value").toString());
    }

    @Test
    void statistics_filterByStatus() {
        Map<String, Object> args = new HashMap<>();
        args.put("metric", "COUNT");
        args.put("status", "DRAFT");
        ToolResult result = registry.dispatch("get_statistics", args);
        assertTrue(result.isSuccess());
        assertEquals("1", ((Map<?, ?>) result.getData()).get("value").toString());
    }

    @Test
    void statistics_invalidMetric_fails() {
        Map<String, Object> args = new HashMap<>();
        args.put("metric", "UNKNOWN");
        ToolResult result = registry.dispatch("get_statistics", args);
        assertFalse(result.isSuccess());
    }

    @Test
    void statistics_missingMetric_fails() {
        ToolResult result = registry.dispatch("get_statistics", new HashMap<>());
        assertFalse(result.isSuccess());
    }

    @Test
    void unknownTool_rejected() {
        ToolResult result = registry.dispatch("drop_database", new HashMap<>());
        assertFalse(result.isSuccess());
    }

    @Test
    void saveNote_valid_persists() {
        long before = noteRepository.count();
        Map<String, Object> args = new HashMap<>();
        args.put("content", "统计：共2个方案，总预算1700");
        ToolResult result = registry.dispatch("save_statistics_note", args);
        assertTrue(result.isSuccess());
        assertEquals(before + 1, noteRepository.count());
    }

    @Test
    void saveNote_blankOrTooLong_fails() {
        ToolResult blank = registry.dispatch("save_statistics_note", new HashMap<>());
        assertFalse(blank.isSuccess());

        Map<String, Object> args = new HashMap<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 501; i++) {
            sb.append('字');
        }
        args.put("content", sb.toString());
        ToolResult tooLong = registry.dispatch("save_statistics_note", args);
        assertFalse(tooLong.isSuccess());
    }
}
