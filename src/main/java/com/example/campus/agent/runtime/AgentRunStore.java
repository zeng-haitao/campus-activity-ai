package com.example.campus.agent.runtime;

import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 运行状态存储：按任务编号管理 AgentRun。
 */
@Component
public class AgentRunStore {

    private final ConcurrentHashMap<String, AgentRun> runs = new ConcurrentHashMap<>();

    public AgentRun create(String goal, int maxSteps) {
        String runId = "run-" + UUID.randomUUID().toString().substring(0, 8);
        AgentRun run = new AgentRun(runId, goal, maxSteps, System.currentTimeMillis());
        runs.put(runId, run);
        return run;
    }

    public AgentRun get(String runId) {
        return runs.get(runId);
    }

    public java.util.Collection<AgentRun> list() {
        return runs.values();
    }
}
