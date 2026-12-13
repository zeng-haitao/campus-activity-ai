package com.example.campus.agent.tool;

import com.example.campus.entity.Plan;
import com.example.campus.repository.PlanRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 只读工具：查询系统中的活动方案列表。
 */
@Component
public class ListPlansTool implements Tool {

    private final PlanRepository repository;

    public ListPlansTool(PlanRepository repository) {
        this.repository = repository;
    }

    @Override
    public String name() {
        return "list_plans";
    }

    @Override
    public String description() {
        return "查询系统中全部活动方案，返回编号、标题、状态、参与人数与预算。";
    }

    @Override
    public List<ToolParameter> parameters() {
        return Collections.emptyList();
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Plan plan : repository.findAll()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", plan.getId());
            item.put("title", plan.getTitle());
            item.put("status", plan.getStatus() == null ? null : plan.getStatus().name());
            item.put("participantCount", plan.getParticipantCount());
            item.put("budget", plan.getBudgetLimit());
            result.add(item);
        }
        return ToolResult.ok(result);
    }
}
