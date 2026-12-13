package com.example.campus;

import com.example.campus.ai.ChatRequest;
import com.example.campus.ai.ChatResponse;
import com.example.campus.ai.FunctionCall;
import com.example.campus.ai.LlmClient;
import com.example.campus.ai.ToolCall;
import com.example.campus.agent.runtime.AgentRun;
import com.example.campus.agent.runtime.AgentStatus;
import com.example.campus.agent.runtime.AgentHarness;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Agent 控制流测试：用 Mock 模型触发步数上限、工具异常与参数错误。
 */
@SpringBootTest
class AgentControlTest {

    @MockBean
    private LlmClient llm;

    @Autowired
    private AgentHarness harness;

    @Test
    void reachesStepLimit() {
        when(llm.complete(any(), any()))
                .thenReturn(toolResponse("c1", "list_plans", "{}"));

        AgentRun run = harness.start("请反复查询方案");
        awaitTerminal(run, 20000L);

        assertEquals(AgentStatus.STOPPED, run.getStatus());
        assertEquals(6, run.getStepCount());
        assertTrue(run.getErrorReason().contains("步数"));
    }

    @Test
    void unknownToolErrorFedBack() {
        when(llm.complete(any(), any()))
                .thenReturn(toolResponse("c1", "rm_system", "{}"))
                .thenReturn(finalResponse("共2个方案，总预算1700"));

        AgentRun run = harness.start("统计方案");
        awaitTerminal(run, 20000L);

        assertTrue(hasToolError(run, "未授权"));
        assertEquals(AgentStatus.SUCCESS, run.getStatus());
    }

    @Test
    void invalidArgumentFedBack() {
        when(llm.complete(any(), any()))
                .thenReturn(toolResponse("c1", "get_statistics", "{\"metric\":\"BAD\"}"))
                .thenReturn(finalResponse("共2个方案，总预算1700"));

        AgentRun run = harness.start("统计方案");
        awaitTerminal(run, 20000L);

        assertTrue(hasToolError(run, "非法"));
        assertEquals(AgentStatus.SUCCESS, run.getStatus());
    }

    private boolean hasToolError(AgentRun run, String keyword) {
        for (ChatRequest.Message message : run.getMessages()) {
            if ("tool".equals(message.getRole())
                    && message.getContent() != null
                    && message.getContent().contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private ChatResponse toolResponse(String id, String name, String argsJson) {
        FunctionCall functionCall = new FunctionCall();
        functionCall.setName(name);
        functionCall.setArguments(argsJson);
        ToolCall toolCall = new ToolCall();
        toolCall.setId(id);
        toolCall.setFunction(functionCall);

        ChatRequest.Message message = new ChatRequest.Message();
        message.setRole("assistant");
        message.setToolCalls(Collections.singletonList(toolCall));
        return responseWith(message);
    }

    private ChatResponse finalResponse(String text) {
        return responseWith(new ChatRequest.Message("assistant", text));
    }

    private ChatResponse responseWith(ChatRequest.Message message) {
        ChatResponse.Choice choice = new ChatResponse.Choice();
        choice.setMessage(message);
        ChatResponse response = new ChatResponse();
        response.setChoices(Collections.singletonList(choice));
        return response;
    }

    private void awaitTerminal(AgentRun run, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline
                && (run.getStatus() == AgentStatus.RUNNING
                || run.getStatus() == AgentStatus.WAITING_CONFIRMATION)) {
            try {
                Thread.sleep(300L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
