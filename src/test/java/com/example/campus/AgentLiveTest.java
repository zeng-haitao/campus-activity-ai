package com.example.campus;

import com.example.campus.agent.runtime.AgentRun;
import com.example.campus.agent.runtime.AgentStatus;
import com.example.campus.agent.runtime.AgentHarness;
import com.example.campus.repository.AgentNoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Agent 真实运行测试：正常完成、人工确认同意与拒绝。
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*")
class AgentLiveTest {

    @Autowired
    private AgentHarness harness;

    @Autowired
    private AgentNoteRepository noteRepository;

    @Test
    void normalRun_completesSuccessfully() {
        AgentRun run = harness.start("系统里现在有多少个方案？各状态分别有几个？总预算是多少？");
        awaitTerminal(run, 60000L);

        assertEquals(AgentStatus.SUCCESS, run.getStatus());
        assertTrue(run.getFinalAnswer().contains("2"));
        assertTrue(run.getFinalAnswer().contains("1700"));
    }

    @Test
    void confirmationApproved_persistsNote() throws Exception {
        long before = noteRepository.count();
        AgentRun run = harness.start("请统计方案数量和总预算，并把统计结论保存为一条备注。");
        awaitState(run, 45000L, AgentStatus.WAITING_CONFIRMATION);
        harness.confirm(run.getRunId(), true);
        awaitTerminal(run, 45000L);

        assertEquals(AgentStatus.SUCCESS, run.getStatus());
        assertEquals(before + 1, noteRepository.count());
    }

    @Test
    void confirmationRejected_noteNotPersisted() {
        long before = noteRepository.count();
        AgentRun run = harness.start("请统计方案数量和总预算，并把统计结论保存为一条备注。");
        awaitState(run, 45000L, AgentStatus.WAITING_CONFIRMATION);
        harness.confirm(run.getRunId(), false);
        awaitTerminal(run, 45000L);

        assertEquals(before, noteRepository.count());
    }

    private void awaitTerminal(AgentRun run, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline && isNonTerminal(run)) {
            sleepQuiet();
        }
    }

    private boolean isNonTerminal(AgentRun run) {
        return run.getStatus() == AgentStatus.RUNNING
                || run.getStatus() == AgentStatus.WAITING_CONFIRMATION;
    }

    private void awaitState(AgentRun run, long timeoutMs, AgentStatus expected) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline && run.getStatus() != expected) {
            sleepQuiet();
        }
        assertEquals(expected, run.getStatus());
    }

    private void sleepQuiet() {
        try {
            Thread.sleep(500L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
