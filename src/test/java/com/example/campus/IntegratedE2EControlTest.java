package com.example.campus;

import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanStatus;
import com.example.campus.generator.GeneratedPlan;
import com.example.campus.generator.GeneratedSection;
import com.example.campus.generator.GenerationInput;
import com.example.campus.generator.GenerationResult;
import com.example.campus.dto.PlanResponse;
import com.example.campus.integration.TaskResponse;
import com.example.campus.repository.PlanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 集成端到端控制流测试，Mock 生成服务，无需 API Key，覆盖正常、错误、失败、取消、交错、保存等。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IntegratedE2EControlTest {

    private static final List<String> SECTIONS = Arrays.asList(
            "活动目标", "流程安排", "物资清单", "预算明细", "人员分工", "风险预案");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PlanRepository planRepository;

    @MockBean
    private com.example.campus.generator.PlanGenerationService generationService;

    @Test
    void case1_generateThenSave_persistsWithSixSections() throws Exception {
        mockSuccess();
        String taskId = submit(validInput());
        TaskResponse ready = await(taskId, "SUCCESS");
        assertNull(ready.getPersistedPlanId());

        ResponseEntity<TaskResponse> save = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save", ready.getResult().getPlan(), TaskResponse.class);
        TaskResponse saved = save.getBody();
        assertNotNull(saved.getPersistedPlanId());

        Plan plan = planRepository.findById(saved.getPersistedPlanId()).orElseThrow(Exception::new);
        assertEquals(PlanStatus.GENERATED, plan.getStatus());
        PlanResponse detail = restTemplate.getForObject(
                "/api/plans/" + saved.getPersistedPlanId(), PlanResponse.class);
        assertEquals(6, detail.getSections().size());
    }

    @Test
    void case2_confirm_changesToConfirmed() throws Exception {
        mockSuccess();
        String taskId = submit(validInput());
        await(taskId, "SUCCESS");
        restTemplate.postForEntity("/api/integrated/tasks/" + taskId + "/save",
                generationResult().getPlan(), TaskResponse.class);
        TaskResponse saved = await(taskId, "SUCCESS");

        ResponseEntity<String> confirm = restTemplate.postForEntity(
                "/api/integrated/plans/" + saved.getPersistedPlanId() + "/confirm", null, String.class);
        assertEquals(HttpStatus.OK, confirm.getStatusCode());
        assertEquals(PlanStatus.CONFIRMED,
                planRepository.findById(saved.getPersistedPlanId()).get().getStatus());
    }

    @Test
    void case3_invalidInput_returns400() {
        GenerationInput bad = validInput();
        bad.setBudgetLimit(null);
        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/integrated/generate?version=V2", bad, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }

    @Test
    void case4_generationFailed_taskFailsAndNoPersist() throws Exception {
        long before = planRepository.count();
        when(generationService.generate(any(), anyString(), anyString())).thenReturn(failedResult());
        String taskId = submit(validInput());
        TaskResponse terminal = await(taskId, "FAILED");
        assertNull(terminal.getPersistedPlanId());
        assertEquals(before, planRepository.count());
    }

    @Test
    void case5_cancelBeforeResult_cancelledNoPersist() throws Exception {
        // 让生成服务阻塞，模拟处理中，先取消
        when(generationService.generate(any(), anyString(), anyString())).thenAnswer(inv -> {
            Thread.sleep(3000);
            return generationResult();
        });
        String taskId = submit(validInput());
        Thread.sleep(300);
        restTemplate.postForEntity("/api/integrated/tasks/" + taskId + "/cancel", null, TaskResponse.class);
        TaskResponse terminal = await(taskId, "CANCELLED");
        assertEquals("CANCELLED", terminal.getStatus());
    }

    @Test
    void case6_twoInterleavedTasks_doNotMix() throws Exception {
        mockSuccess();
        String t1 = submit(validInput());
        String t2 = submit(validInput());
        await(t1, "SUCCESS");
        await(t2, "SUCCESS");
        assertFalse(t1.equals(t2));
        assertNotNull(restTemplate.getForObject("/api/integrated/tasks/" + t1, TaskResponse.class).getTaskId());
        assertNotNull(restTemplate.getForObject("/api/integrated/tasks/" + t2, TaskResponse.class).getTaskId());
    }

    @Test
    void case7_saveIsIdempotent_samePlanId() throws Exception {
        mockSuccess();
        String taskId = submit(validInput());
        await(taskId, "SUCCESS");
        GeneratedPlan plan = generationResult().getPlan();
        ResponseEntity<TaskResponse> first = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save", plan, TaskResponse.class);
        ResponseEntity<TaskResponse> second = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save", plan, TaskResponse.class);
        assertEquals(first.getBody().getPersistedPlanId(), second.getBody().getPersistedPlanId());
    }

    @Test
    void case8_discard_cancelledNoPersist() throws Exception {
        mockSuccess();
        String taskId = submit(validInput());
        await(taskId, "SUCCESS");
        restTemplate.postForEntity("/api/integrated/tasks/" + taskId + "/discard", null, TaskResponse.class);
        TaskResponse terminal = await(taskId, "CANCELLED");
        assertNull(terminal.getPersistedPlanId());
    }

    @Test
    void case9_refreshRecovery_taskStillQueryable() throws Exception {
        mockSuccess();
        String taskId = submit(validInput());
        await(taskId, "SUCCESS");
        TaskResponse reloaded = restTemplate.getForObject(
                "/api/integrated/tasks/" + taskId, TaskResponse.class);
        assertEquals("SUCCESS", reloaded.getStatus());
    }

    @Test
    void case10_aiUnavailableThrows_failsNoPersistThenRetrySucceeds() throws Exception {
        long before = planRepository.count();
        // 故障注入：生成服务抛异常，模拟模型超时/网络中断，任务失败且不落库
        when(generationService.generate(any(), anyString(), anyString()))
                .thenThrow(new RuntimeException("调用模型超时: Read timed out"));
        String failedTask = submit(validInput());
        TaskResponse terminal = await(failedTask, "FAILED");
        assertEquals("FAILED", terminal.getStatus());
        assertNull(terminal.getPersistedPlanId());
        assertEquals(before, planRepository.count());

        // 故障恢复后重新提交（重试），新任务成功并可保存
        org.mockito.Mockito.reset(generationService);
        mockSuccess();
        String retryTask = submit(validInput());
        TaskResponse ready = await(retryTask, "SUCCESS");
        ResponseEntity<TaskResponse> save = restTemplate.postForEntity(
                "/api/integrated/tasks/" + retryTask + "/save",
                ready.getResult().getPlan(), TaskResponse.class);
        assertNotNull(save.getBody().getPersistedPlanId());
        assertEquals(before + 1, planRepository.count());
    }

    @Test
    void case11_saveOnFailedTask_returns409NoPersist() throws Exception {
        long before = planRepository.count();
        when(generationService.generate(any(), anyString(), anyString()))
                .thenThrow(new RuntimeException("网络中断"));
        String taskId = submit(validInput());
        await(taskId, "FAILED");
        // 重试写操作前先核对状态：FAILED 任务保存被拒绝，返回 409 且不落库
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> entity = new HttpEntity<>(headers);
        ResponseEntity<String> save = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save", entity, String.class);
        assertEquals(HttpStatus.CONFLICT, save.getStatusCode());
        assertEquals(before, planRepository.count());
    }

    private void mockSuccess() {
        when(generationService.generate(any(), anyString(), anyString())).thenReturn(generationResult());
    }

    private String submit(GenerationInput input) {
        ResponseEntity<TaskResponse> res = restTemplate.postForEntity(
                "/api/integrated/generate?version=V2", input, TaskResponse.class);
        assertEquals(HttpStatus.ACCEPTED, res.getStatusCode());
        return res.getBody().getTaskId();
    }

    private TaskResponse await(String taskId, String expected) throws InterruptedException {
        for (int i = 0; i < 60; i++) {
            TaskResponse r = restTemplate.getForObject(
                    "/api/integrated/tasks/" + taskId, TaskResponse.class);
            if (r.getStatus().equals(expected) || isTerminal(r)) {
                return r;
            }
            Thread.sleep(150);
        }
        throw new AssertionError("等待任务终态超时: " + expected);
    }

    private boolean isTerminal(TaskResponse r) {
        return Arrays.asList("SUCCESS", "FAILED", "CANCELLED").contains(r.getStatus());
    }

    private GenerationInput validInput() {
        GenerationInput input = new GenerationInput();
        input.setActivityType("主题班会");
        input.setTitle("集成测试活动" + System.nanoTime());
        input.setParticipantCount(40);
        input.setDurationMinutes(40);
        input.setBudgetLimit(new BigDecimal("200"));
        input.setLocation("教学楼");
        return input;
    }

    private GenerationResult generationResult() {
        GenerationResult result = new GenerationResult();
        result.setSuccess(true);
        result.setVersion("V2");
        result.setModelCalls(1);
        result.setTotalTokens(800);
        result.setElapsedMs(3000);
        GeneratedPlan plan = new GeneratedPlan();
        plan.setTitle("测试活动方案");
        plan.setEstimatedBudget(new BigDecimal("100"));
        for (String s : SECTIONS) {
            plan.getSections().add(new GeneratedSection(s, s + "内容"));
        }
        result.setPlan(plan);
        return result;
    }

    private GenerationResult failedResult() {
        GenerationResult result = new GenerationResult();
        result.setSuccess(false);
        result.setErrorType("MODEL_ERROR");
        result.getValidationErrors().add("模型超时");
        return result;
    }
}
