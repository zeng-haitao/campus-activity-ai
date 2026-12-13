package com.example.campus;

import com.example.campus.dto.PlanResponse;
import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanStatus;
import com.example.campus.generator.GenerationInput;
import com.example.campus.integration.TaskResponse;
import com.example.campus.repository.PlanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 真实端到端测试，实际调用 DeepSeek 完成生成、保存、确认全流程，需设置 DEEPSEEK_API_KEY。
 */
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IntegratedE2ELiveTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PlanRepository planRepository;

    @Test
    void live_fullFlow_generateSaveConfirm() throws Exception {
        GenerationInput input = input("志愿服务", "社区环保清洁志愿活动", 30, 120, "600");
        String taskId = submit(input);
        TaskResponse ready = await(taskId, "SUCCESS");
        assertNotNull(ready.getResult());
        assertEquals(6, ready.getResult().getPlan().getSections().size());

        ResponseEntity<TaskResponse> save = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save",
                ready.getResult().getPlan(), TaskResponse.class);
        Long planId = save.getBody().getPersistedPlanId();
        assertNotNull(planId);
        assertEquals(PlanStatus.GENERATED, planRepository.findById(planId).get().getStatus());

        ResponseEntity<String> confirm = restTemplate.postForEntity(
                "/api/integrated/plans/" + planId + "/confirm", null, String.class);
        assertEquals(HttpStatus.OK, confirm.getStatusCode());
        assertEquals(PlanStatus.CONFIRMED, planRepository.findById(planId).get().getStatus());
    }

    @Test
    void live_generateAndSave_persistsSections() throws Exception {
        GenerationInput input = input("学术讲座", "网络安全科普讲座", 100, 90, "800");
        String taskId = submit(input);
        await(taskId, "SUCCESS");
        TaskResponse ready = restTemplate.getForObject(
                "/api/integrated/tasks/" + taskId, TaskResponse.class);
        ResponseEntity<TaskResponse> saveRes = restTemplate.postForEntity(
                "/api/integrated/tasks/" + taskId + "/save",
                ready.getResult().getPlan(), TaskResponse.class);
        Long planId = saveRes.getBody().getPersistedPlanId();

        PlanResponse detail = restTemplate.getForObject(
                "/api/plans/" + planId, PlanResponse.class);
        assertEquals(6, detail.getSections().size());
    }

    private String submit(GenerationInput input) {
        ResponseEntity<TaskResponse> res = restTemplate.postForEntity(
                "/api/integrated/generate?version=V2", input, TaskResponse.class);
        assertEquals(HttpStatus.ACCEPTED, res.getStatusCode());
        return res.getBody().getTaskId();
    }

    private TaskResponse await(String taskId, String expected) throws InterruptedException {
        for (int i = 0; i < 80; i++) {
            TaskResponse r = restTemplate.getForObject(
                    "/api/integrated/tasks/" + taskId, TaskResponse.class);
            if (r.getStatus().equals(expected)
                    || Arrays.asList("FAILED", "CANCELLED").contains(r.getStatus())) {
                return r;
            }
            Thread.sleep(500);
        }
        throw new AssertionError("真实任务等待超时");
    }

    private GenerationInput input(String type, String title, int people, int minutes, String budget) {
        GenerationInput input = new GenerationInput();
        input.setActivityType(type);
        input.setTitle(title + System.nanoTime());
        input.setParticipantCount(people);
        input.setDurationMinutes(minutes);
        input.setBudgetLimit(new BigDecimal(budget));
        input.setLocation("校内");
        return input;
    }
}
