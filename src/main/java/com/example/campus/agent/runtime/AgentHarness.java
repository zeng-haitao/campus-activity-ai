package com.example.campus.agent.runtime;

import com.example.campus.ai.ChatRequest;
import com.example.campus.ai.ChatResponse;
import com.example.campus.ai.LlmClient;
import com.example.campus.ai.ToolCall;
import com.example.campus.ai.ToolDefinition;
import com.example.campus.agent.ToolSchemas;
import com.example.campus.agent.tool.Tool;
import com.example.campus.agent.tool.ToolRegistry;
import com.example.campus.agent.tool.ToolResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 运行时 Harness：组织模型与工具的循环、检查、停止控制与日志。
 */
@Component
public class AgentHarness {

    private static final Logger log = LoggerFactory.getLogger(AgentHarness.class);

    private static final int MAX_STEPS = 6;

    private static final long TIME_LIMIT_MS = 60000L;

    private static final long CONFIRM_WAIT_MS = 30000L;

    private static final String SYSTEM_PROMPT =
            "你是校园活动平台的统计助手。请使用提供的工具查询真实数据并完成统计，"
                    + "依据工具返回结果回答，不要编造数字；需要保存备注时调用对应工具。";

    private final LlmClient llm;

    private final ToolRegistry toolRegistry;

    private final AgentRunStore store;

    private final ObjectMapper objectMapper;

    private final List<ToolDefinition> toolDefinitions;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    public AgentHarness(LlmClient llm, ToolRegistry toolRegistry,
                        AgentRunStore store, ObjectMapper objectMapper) {
        this.llm = llm;
        this.toolRegistry = toolRegistry;
        this.store = store;
        this.objectMapper = objectMapper;
        this.toolDefinitions = ToolSchemas.build(toolRegistry.list());
    }

    /**
     * 启动一次 Agent 运行，异步执行循环。
     */
    public AgentRun start(String goal) {
        AgentRun run = store.create(goal, MAX_STEPS);
        run.getMessages().add(new ChatRequest.Message("system", SYSTEM_PROMPT));
        run.getMessages().add(new ChatRequest.Message("user", goal));
        executor.submit(() -> runLoop(run));
        return run;
    }

    /**
     * 用户对当前待确认操作给出决定。
     */
    public void confirm(String runId, boolean approved) {
        AgentRun run = store.get(runId);
        if (run == null) {
            return;
        }
        synchronized (run) {
            run.setConfirmation(approved);
            run.notifyAll();
        }
    }

    /**
     * 请求终止运行，并唤醒可能正在等待确认的循环。
     */
    public void cancel(String runId) {
        AgentRun run = store.get(runId);
        if (run == null) {
            return;
        }
        run.requestCancel();
        synchronized (run) {
            run.notifyAll();
        }
    }

    private void runLoop(AgentRun run) {
        long deadline = run.getStartMs() + TIME_LIMIT_MS;
        try {
            while (run.getStepCount() < run.getMaxSteps()
                    && !run.isCancelRequested()
                    && System.currentTimeMillis() < deadline) {

                long t0 = System.currentTimeMillis();
                ChatResponse response = llm.complete(run.getMessages(), toolDefinitions);
                ChatRequest.Message assistant = response.getChoices().get(0).getMessage();
                run.getMessages().add(assistant);

                List<ToolCall> calls = assistant.getToolCalls();
                if (calls == null || calls.isEmpty()) {
                    String answer = assistant.getContent() == null ? "" : assistant.getContent();
                    if (checkSuccess(answer)) {
                        finish(run, AgentStatus.SUCCESS, answer, null);
                        return;
                    }
                    run.getMessages().add(new ChatRequest.Message("user",
                            "你给出的数字与系统数据不一致，请重新调用工具核对后再回答。"));
                    run.getStepRecords().add(new AgentStepRecord(run.getStepCount(),
                            "RESULT_MISMATCH", null, null, null,
                            "数字核对未通过", System.currentTimeMillis() - t0));
                    continue;
                }

                for (ToolCall call : calls) {
                    Map<String, Object> args = parseArgs(call);
                    String name = call.getFunction().getName();
                    Tool tool = toolRegistry.find(name);
                    long c0 = System.currentTimeMillis();

                    if (tool == null) {
                        addToolMessage(run, call.getId(), ToolResult.fail("未授权或不存在的工具：" + name));
                        continue;
                    }
                    if (tool.requiresConfirmation()
                            && !awaitConfirmation(run, call, args)) {
                        addToolMessage(run, call.getId(), ToolResult.fail("用户未确认，操作未执行"));
                        run.getStepRecords().add(new AgentStepRecord(run.getStepCount(),
                                "CONFIRM_REJECT", name, summarize(args), null,
                                "用户拒绝或确认超时", System.currentTimeMillis() - c0));
                        continue;
                    }

                    ToolResult result = toolRegistry.dispatch(name, args);
                    addToolMessage(run, call.getId(), result);
                    run.getStepRecords().add(new AgentStepRecord(run.getStepCount(),
                            "TOOL_CALL", name, summarize(args),
                            result.isSuccess() ? summarize(result.getData()) : null,
                            result.isSuccess() ? null : result.getError(),
                            System.currentTimeMillis() - c0));
                }
                run.setStepCount(run.getStepCount() + 1);
            }

            if (run.isCancelRequested()) {
                finish(run, AgentStatus.STOPPED, run.getFinalAnswer(), "用户主动终止");
            } else if (run.getStepCount() >= run.getMaxSteps()) {
                finish(run, AgentStatus.STOPPED, run.getFinalAnswer(), "达到最大步数限制");
            } else {
                finish(run, AgentStatus.STOPPED, run.getFinalAnswer(), "达到总运行时限");
            }
        } catch (Exception ex) {
            log.error("Agent 运行异常 runId={}", run.getRunId(), ex);
            finish(run, AgentStatus.FAILED, run.getFinalAnswer(), "运行异常：" + ex.getMessage());
        }
    }

    /**
     * 等待用户确认，返回是否同意；超时或取消视为拒绝。
     */
    private boolean awaitConfirmation(AgentRun run, ToolCall call, Map<String, Object> args) {
        run.setPending(new PendingToolCall(call.getId(), call.getFunction().getName(), args));
        run.setConfirmation(null);
        run.setStatus(AgentStatus.WAITING_CONFIRMATION);

        long waitDeadline = System.currentTimeMillis() + CONFIRM_WAIT_MS;
        synchronized (run) {
            while (run.getConfirmation() == null
                    && System.currentTimeMillis() < waitDeadline
                    && !run.isCancelRequested()) {
                long remain = waitDeadline - System.currentTimeMillis();
                try {
                    run.wait(Math.max(remain, 1L));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        Boolean decision = run.getConfirmation();
        run.setPending(null);
        run.setStatus(AgentStatus.RUNNING);
        if (run.isCancelRequested() || decision == null) {
            return false;
        }
        return decision;
    }

    /**
     * 成功标准：独立统计方案数与总预算，核对最终回答中的关键数字。
     */
    private boolean checkSuccess(String answer) {
        Map<String, Object> countArgs = new HashMap<>();
        countArgs.put("metric", "COUNT");
        ToolResult countResult = toolRegistry.dispatch("get_statistics", countArgs);
        Map<String, Object> budgetArgs = new HashMap<>();
        budgetArgs.put("metric", "TOTAL_BUDGET");
        ToolResult budgetResult = toolRegistry.dispatch("get_statistics", budgetArgs);

        if (!countResult.isSuccess() || !budgetResult.isSuccess()) {
            return false;
        }
        String count = ((Map<?, ?>) countResult.getData()).get("value").toString();
        String budget = new BigDecimal(
                ((Map<?, ?>) budgetResult.getData()).get("value").toString())
                .toPlainString();
        String budgetInt = budget.contains(".")
                ? budget.substring(0, budget.indexOf('.')) : budget;
        return answer.contains(count) && answer.contains(budgetInt);
    }

    private void addToolMessage(AgentRun run, String toolCallId, ToolResult result) {
        String content;
        try {
            content = result.isSuccess()
                    ? objectMapper.writeValueAsString(result.getData())
                    : "{\"error\":\"" + safe(result.getError()) + "\"}";
        } catch (Exception ex) {
            content = "{\"error\":\"结果序列化失败\"}";
        }
        ChatRequest.Message message = new ChatRequest.Message();
        message.setRole("tool");
        message.setContent(content);
        message.setToolCallId(toolCallId);
        run.getMessages().add(message);
    }

    private Map<String, Object> parseArgs(ToolCall call) {
        String json = call.getFunction().getArguments();
        if (json == null || json.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception ex) {
            return new HashMap<>();
        }
    }

    private void finish(AgentRun run, AgentStatus status, String answer, String reason) {
        run.setStatus(status);
        run.setFinalAnswer(answer);
        run.setErrorReason(reason);
        run.setEndMs(System.currentTimeMillis());
        log.info("Agent 结束 runId={} status={} steps={} reason={}",
                run.getRunId(), status, run.getStepCount(), reason);
    }

    private String summarize(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString();
        return text.length() > 80 ? text.substring(0, 80) + "..." : text;
    }

    private String safe(String text) {
        return text == null ? "" : text.replace("\"", "'");
    }
}
