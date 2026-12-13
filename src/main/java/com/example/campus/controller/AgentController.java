package com.example.campus.controller;

import com.example.campus.agent.runtime.AgentRun;
import com.example.campus.agent.runtime.AgentRunStore;
import com.example.campus.agent.runtime.AgentHarness;
import com.example.campus.exception.ResourceNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

/**
 * 单 Agent 的运行、查询、确认与终止接口。
 */
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentHarness harness;

    private final AgentRunStore store;

    public AgentController(AgentHarness harness, AgentRunStore store) {
        this.harness = harness;
        this.store = store;
    }

    @PostMapping("/run")
    public AgentRunResponse run(@Valid @RequestBody RunRequest request) {
        return new AgentRunResponse(harness.start(request.getGoal()));
    }

    @GetMapping("/{runId}")
    public AgentRunResponse get(@PathVariable String runId) {
        AgentRun run = store.get(runId);
        if (run == null) {
            throw new ResourceNotFoundException("Agent 运行不存在：" + runId);
        }
        return new AgentRunResponse(run);
    }

    @PostMapping("/{runId}/cancel")
    public AgentRunResponse cancel(@PathVariable String runId) {
        harness.cancel(runId);
        return get(runId);
    }

    @PostMapping("/{runId}/confirm")
    public AgentRunResponse confirm(@PathVariable String runId,
                                    @Valid @RequestBody ConfirmRequest request) {
        harness.confirm(runId, request.isApproved());
        return get(runId);
    }

    public static class RunRequest {

        @NotBlank(message = "目标不能为空")
        private String goal;

        public String getGoal() {
            return goal;
        }

        public void setGoal(String goal) {
            this.goal = goal;
        }
    }

    public static class ConfirmRequest {

        private boolean approved;

        public boolean isApproved() {
            return approved;
        }

        public void setApproved(boolean approved) {
            this.approved = approved;
        }
    }
}
