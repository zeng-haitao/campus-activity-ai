package com.example.campus.controller;

import com.example.campus.dto.PlanResponse;
import com.example.campus.generator.GeneratedPlan;
import com.example.campus.generator.GenerationInput;
import com.example.campus.integration.GenerationTask;
import com.example.campus.integration.IntegratedGenerationService;
import com.example.campus.integration.TaskResponse;
import com.example.campus.service.PlanService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * AI 能力与基础软件集成接口：异步生成、状态查询、取消、确认落库。
 */
@RestController
@RequestMapping("/api/integrated")
public class IntegratedController {

    private final IntegratedGenerationService integratedGenerationService;
    private final PlanService planService;

    public IntegratedController(IntegratedGenerationService integratedGenerationService,
                                PlanService planService) {
        this.integratedGenerationService = integratedGenerationService;
        this.planService = planService;
    }

    @PostMapping("/generate")
    public ResponseEntity<TaskResponse> generate(@Valid @RequestBody GenerationInput input,
                                                 @RequestParam(defaultValue = "V2") String version) {
        GenerationTask task = integratedGenerationService.submit(input, version);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(TaskResponse.from(task));
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> task(@PathVariable String taskId) {
        GenerationTask task = integratedGenerationService.get(taskId);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(TaskResponse.from(task));
    }

    @PostMapping("/tasks/{taskId}/cancel")
    public ResponseEntity<TaskResponse> cancel(@PathVariable String taskId) {
        GenerationTask task = integratedGenerationService.get(taskId);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        integratedGenerationService.cancel(taskId);
        return ResponseEntity.ok(TaskResponse.from(integratedGenerationService.get(taskId)));
    }

    @PostMapping("/tasks/{taskId}/save")
    public ResponseEntity<TaskResponse> save(@PathVariable String taskId,
                                             @RequestBody(required = false) GeneratedPlan edited) {
        GenerationTask task = integratedGenerationService.get(taskId);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        integratedGenerationService.saveTask(taskId, edited);
        return ResponseEntity.ok(TaskResponse.from(integratedGenerationService.get(taskId)));
    }

    @PostMapping("/tasks/{taskId}/discard")
    public ResponseEntity<TaskResponse> discard(@PathVariable String taskId) {
        GenerationTask task = integratedGenerationService.get(taskId);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        integratedGenerationService.discard(taskId);
        return ResponseEntity.ok(TaskResponse.from(integratedGenerationService.get(taskId)));
    }

    @PostMapping("/plans/{id}/confirm")
    public PlanResponse confirm(@PathVariable Long id) {
        return planService.confirm(id);
    }
}
