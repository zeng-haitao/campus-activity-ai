package com.example.campus.agent.tool;

import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanStatus;
import com.example.campus.repository.PlanRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 只读工具：按指标统计方案数量或预算。
 */
@Component
public class StatisticsTool implements Tool {

    static final Set<String> METRICS = new java.util.LinkedHashSet<>(
            Arrays.asList("COUNT", "TOTAL_BUDGET", "AVG_BUDGET"));

    static final Set<String> STATUSES = Arrays.stream(PlanStatus.values())
            .map(Enum::name).collect(Collectors.toSet());

    private final PlanRepository repository;

    public StatisticsTool(PlanRepository repository) {
        this.repository = repository;
    }

    @Override
    public String name() {
        return "get_statistics";
    }

    @Override
    public String description() {
        return "按指标统计方案：COUNT 数量、TOTAL_BUDGET 预算汇总、AVG_BUDGET 平均预算，可按状态过滤。";
    }

    @Override
    public List<ToolParameter> parameters() {
        return Arrays.asList(
                new ToolParameter("metric", "string",
                        "统计指标：COUNT/TOTAL_BUDGET/AVG_BUDGET", true, new java.util.ArrayList<>(METRICS)),
                new ToolParameter("status", "string",
                        "可选，按状态过滤：DRAFT/GENERATED/CONFIRMED", false, new java.util.ArrayList<>(STATUSES)));
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String metric = ArgValidator.requireEnum(args, "metric", METRICS);
        String status = ArgValidator.optionalEnum(args, "status", STATUSES);

        List<Plan> plans = repository.findAll();
        if (status != null) {
            PlanStatus filter = PlanStatus.valueOf(status);
            plans = plans.stream()
                    .filter(p -> filter.equals(p.getStatus()))
                    .collect(Collectors.toList());
        }

        BigDecimal value;
        if ("COUNT".equals(metric)) {
            value = BigDecimal.valueOf(plans.size());
        } else {
            BigDecimal total = BigDecimal.ZERO;
            for (Plan plan : plans) {
                if (plan.getBudgetLimit() != null) {
                    total = total.add(plan.getBudgetLimit());
                }
            }
            if ("AVG_BUDGET".equals(metric)) {
                value = plans.isEmpty() ? BigDecimal.ZERO
                        : total.divide(BigDecimal.valueOf(plans.size()), 2, RoundingMode.HALF_UP);
            } else {
                value = total;
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("metric", metric);
        data.put("status", status);
        data.put("sampleSize", plans.size());
        data.put("value", value);
        return ToolResult.ok(data);
    }
}
