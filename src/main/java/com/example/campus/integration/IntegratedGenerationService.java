package com.example.campus.integration;

import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanSection;
import com.example.campus.entity.PlanStatus;
import com.example.campus.generator.GeneratedPlan;
import com.example.campus.generator.GeneratedSection;
import com.example.campus.generator.GenerationInput;
import com.example.campus.generator.GenerationResult;
import com.example.campus.generator.PlanGenerationService;
import com.example.campus.exception.ResourceNotFoundException;
import com.example.campus.repository.PlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 集成编排：提交异步生成任务，成功后把方案落库为 Plan、PlanSection，处理取消与失败降级。
 */
@Service
public class IntegratedGenerationService {

    private static final Logger log = LoggerFactory.getLogger(IntegratedGenerationService.class);

    private final ExecutorService executor = Executors.newCachedThreadPool();

    private final GenerationTaskStore taskStore;
    private final PlanGenerationService planGenerationService;
    private final PlanRepository planRepository;

    public IntegratedGenerationService(GenerationTaskStore taskStore,
                                       PlanGenerationService planGenerationService,
                                       PlanRepository planRepository) {
        this.taskStore = taskStore;
        this.planGenerationService = planGenerationService;
        this.planRepository = planRepository;
    }

    public GenerationTask submit(GenerationInput input, String version) {
        String taskId = "task-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        GenerationTask task = new GenerationTask(taskId, input, version);
        taskStore.save(task);
        executor.submit(() -> runTask(taskId));
        log.info("提交集成生成任务 taskId={} version={}", taskId, version);
        return task;
    }

    public GenerationTask get(String taskId) {
        return taskStore.get(taskId);
    }

    public void runTask(String taskId) {
        GenerationTask task = taskStore.get(taskId);
        if (task == null) {
            return;
        }
        task.setStatus(GenerationTaskStatus.PROCESSING);
        try {
            if (task.isCancelRequested()) {
                markCancelled(task);
                return;
            }
            GenerationResult result = planGenerationService.generate(
                    task.getInput(), task.getVersion(), taskId);
            task.setGenerationResult(result);

            // 落库前再次检查取消，迟到结果在已取消时丢弃，不写入数据
            if (task.isCancelRequested()) {
                markCancelled(task);
                return;
            }
            if (!result.isSuccess() || result.getPlan() == null) {
                task.setStatus(GenerationTaskStatus.FAILED);
                task.setErrorMessage(String.join("；", result.getValidationErrors()));
                task.setFinishedAt(LocalDateTime.now());
                log.warn("生成失败，任务进入FAILED可降级 taskId={}", taskId);
                return;
            }

            task.setStatus(GenerationTaskStatus.SUCCESS);
            task.setFinishedAt(LocalDateTime.now());
            log.info("生成就绪，等待用户预览编辑后保存 taskId={}", taskId);
        } catch (Exception ex) {
            task.setStatus(GenerationTaskStatus.FAILED);
            task.setErrorMessage(ex.getMessage());
            task.setFinishedAt(LocalDateTime.now());
            log.warn("集成任务异常 taskId={} reason={}", taskId, ex.getMessage());
        }
    }

    public boolean cancel(String taskId) {
        GenerationTask task = taskStore.get(taskId);
        if (task == null) {
            return false;
        }
        task.requestCancel();
        if (task.getStatus() == GenerationTaskStatus.PENDING
                || task.getStatus() == GenerationTaskStatus.PROCESSING) {
            // 模型HTTP调用无法即时中断，若尚未落库则由runTask检查后转CANCELLED
            if (task.getPersistedPlanId() == null && task.getGenerationResult() == null) {
                task.setStatus(GenerationTaskStatus.CANCELLED);
                task.setFinishedAt(LocalDateTime.now());
            }
        }
        log.info("请求取消任务 taskId={}", taskId);
        return true;
    }

    /**
     * 保存任务：把用户预览（可能编辑）后的方案落库，幂等，重复调用返回同一编号。
     */
    public synchronized Long saveTask(String taskId, GeneratedPlan edited) {
        GenerationTask task = requireTask(taskId);
        if (task.getPersistedPlanId() != null) {
            return task.getPersistedPlanId();
        }
        if (task.getStatus() != GenerationTaskStatus.SUCCESS) {
            throw new IllegalStateException("任务尚未生成就绪，无法保存");
        }
        GeneratedPlan plan = edited != null ? edited : task.getGenerationResult().getPlan();
        Long planId = persist(task.getInput(), plan);
        task.setPersistedPlanId(planId);
        log.info("用户确认保存 taskId={} planId={}", taskId, planId);
        return planId;
    }

    /**
     * 放弃生成结果，标记取消且不落库。
     */
    public void discard(String taskId) {
        GenerationTask task = requireTask(taskId);
        if (task.getPersistedPlanId() == null) {
            task.setStatus(GenerationTaskStatus.CANCELLED);
            task.setFinishedAt(LocalDateTime.now());
            log.info("用户放弃结果 taskId={}", taskId);
        }
    }

    private GenerationTask requireTask(String taskId) {
        GenerationTask task = taskStore.get(taskId);
        if (task == null) {
            throw new ResourceNotFoundException("任务不存在, taskId=" + taskId);
        }
        return task;
    }

    private Long persist(GenerationInput input, GeneratedPlan generated) {
        Plan plan = new Plan();
        plan.setActivityType(input.getActivityType());
        plan.setTitle(generated.getTitle() == null ? input.getTitle() : generated.getTitle());
        plan.setParticipantCount(input.getParticipantCount());
        plan.setDurationMinutes(input.getDurationMinutes());
        plan.setBudgetLimit(input.getBudgetLimit());
        plan.setLocation(input.getLocation());
        plan.setSpecialRequirement(input.getSpecialRequirement());
        plan.setStatus(PlanStatus.GENERATED);
        LocalDateTime now = LocalDateTime.now();
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);

        for (GeneratedSection generatedSection : generated.getSections()) {
            PlanSection section = new PlanSection();
            section.setSectionType(generatedSection.getSectionType());
            section.setContent(generatedSection.getContent());
            plan.addSection(section);
        }
        Plan saved = planRepository.save(plan);
        return saved.getId();
    }

    private void markCancelled(GenerationTask task) {
        task.setStatus(GenerationTaskStatus.CANCELLED);
        task.setFinishedAt(LocalDateTime.now());
        log.info("任务已取消且未落库 taskId={}", task.getTaskId());
    }
}
