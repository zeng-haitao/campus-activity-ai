package com.example.campus;

import com.example.campus.dto.PlanRequest;
import com.example.campus.dto.PlanResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 非 AI 基础功能的端到端测试，共 8 个用例。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PlanApiTest {

    @Autowired
    private TestRestTemplate rest;

    private HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private PlanRequest buildRequest(String title) {
        PlanRequest request = new PlanRequest();
        request.setActivityType("主题班会");
        request.setTitle(title);
        request.setParticipantCount(40);
        request.setDurationMinutes(45);
        request.setBudgetLimit(new BigDecimal("200.00"));
        request.setLocation("教学楼A301");
        request.setSpecialRequirement("需要分组讨论");
        return request;
    }

    @Test
    void test1_createShouldReturn201() {
        HttpEntity<PlanRequest> entity = new HttpEntity<>(buildRequest("测试活动A"), jsonHeaders());
        ResponseEntity<PlanResponse> response = rest.postForEntity("/api/plans", entity, PlanResponse.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getId());
        assertEquals("DRAFT", response.getBody().getStatus());
    }

    @Test
    void test2_blankTitleShouldReturn400() {
        PlanRequest request = buildRequest("");
        HttpEntity<PlanRequest> entity = new HttpEntity<>(request, jsonHeaders());
        ResponseEntity<String> response = rest.postForEntity("/api/plans", entity, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void test3_negativeBudgetShouldReturn400() {
        PlanRequest request = buildRequest("测试活动C");
        request.setBudgetLimit(new BigDecimal("-1"));
        HttpEntity<PlanRequest> entity = new HttpEntity<>(request, jsonHeaders());
        ResponseEntity<String> response = rest.postForEntity("/api/plans", entity, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void test4_duplicateTitleShouldReturn409() {
        HttpEntity<PlanRequest> first = new HttpEntity<>(buildRequest("测试活动D"), jsonHeaders());
        assertEquals(HttpStatus.CREATED, rest.postForEntity("/api/plans", first, PlanResponse.class).getStatusCode());
        HttpEntity<PlanRequest> second = new HttpEntity<>(buildRequest("测试活动D"), jsonHeaders());
        ResponseEntity<String> response = rest.postForEntity("/api/plans", second, String.class);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    void test5_sampleDetailShouldContainSections() {
        ResponseEntity<PlanResponse> response = rest.getForEntity("/api/plans/1", PlanResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().getSections().size());
    }

    @Test
    void test6_unknownIdShouldReturn404() {
        ResponseEntity<String> response = rest.getForEntity("/api/plans/999", String.class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void test7_updateShouldPersistChanges() {
        HttpEntity<PlanRequest> createEntity = new HttpEntity<>(buildRequest("测试活动G"), jsonHeaders());
        PlanResponse created = rest.postForEntity("/api/plans", createEntity, PlanResponse.class).getBody();
        assertNotNull(created);

        PlanRequest changed = buildRequest("测试活动G-改");
        changed.setParticipantCount(60);
        HttpEntity<PlanRequest> putEntity = new HttpEntity<>(changed, jsonHeaders());
        ResponseEntity<PlanResponse> putResponse = rest.exchange(
                "/api/plans/" + created.getId(),
                org.springframework.http.HttpMethod.PUT, putEntity, PlanResponse.class);
        assertEquals(HttpStatus.OK, putResponse.getStatusCode());
        assertNotNull(putResponse.getBody());
        assertEquals("测试活动G-改", putResponse.getBody().getTitle());
        assertEquals(60, putResponse.getBody().getParticipantCount());
    }

    @Test
    void test8_sampleChineseShouldBeCorrectAfterEncodingFix() {
        ResponseEntity<PlanResponse> response = rest.getForEntity("/api/plans/1", PlanResponse.class);
        assertNotNull(response.getBody());
        // 修复 data.sql 编码后，样例中文应正确显示
        assertEquals("诚信考试主题班会", response.getBody().getTitle());
    }
}
