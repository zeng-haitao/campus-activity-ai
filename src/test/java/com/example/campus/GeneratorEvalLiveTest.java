package com.example.campus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 核心 AI 能力评测：对 V1、V2 运行同一批评测样例，结果写入 eval/results。
 * 需设置 DEEPSEEK_API_KEY，会真实调用模型并产生少量费用。
 */
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".*\\S.*")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GeneratorEvalLiveTest {

    private static final String CASES_FILE = "eval/eval-cases.json";
    private static final String RESULT_DIR = "eval/results";

    @Autowired
    private TestRestTemplate restTemplate;

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Test
    void runEvaluationForBothVersions() throws Exception {
        JsonNode root = mapper.readTree(new File(CASES_FILE));
        JsonNode cases = root.path("cases");
        assertTrue(cases.size() >= 10, "评测样例不少于10个");

        Map<String, List<Map<String, Object>>> all = new LinkedHashMap<>();
        all.put("V1", new ArrayList<>());
        all.put("V2", new ArrayList<>());

        for (JsonNode caseNode : cases) {
            String caseId = caseNode.path("id").asText();
            String category = caseNode.path("category").asText();
            JsonNode input = caseNode.path("input");

            for (String version : new String[]{"V1", "V2"}) {
                Map<String, Object> record = runOne(caseId, category, input, version);
                all.get(version).add(record);
            }
        }

        new File(RESULT_DIR).mkdirs();
        for (Map.Entry<String, List<Map<String, Object>>> entry : all.entrySet()) {
            File out = new File(RESULT_DIR, "eval-results-" + entry.getKey().toLowerCase() + ".json");
            mapper.writeValue(out, entry.getValue());
            printSummary(entry.getKey(), entry.getValue());
        }
    }

    private Map<String, Object> runOne(String caseId, String category,
                                       JsonNode input, String version) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(input.toString(), headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/generate?version=" + version, entity, String.class);

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("caseId", caseId);
        record.put("category", category);
        record.put("version", version);
        record.put("httpStatus", response.getStatusCode().value());

        try {
            JsonNode body = mapper.readTree(response.getBody());
            if (response.getStatusCode() == HttpStatus.BAD_REQUEST) {
                record.put("success", false);
                record.put("errorType", body.path("code").asText());
                Map<String, String> fields = new LinkedHashMap<>();
                body.path("fields").fields().forEachRemaining(e -> fields.put(e.getKey(), e.getValue().asText()));
                record.put("fields", fields);
            } else {
                record.put("success", body.path("success").asBoolean());
                record.put("errorType", textOrNull(body, "errorType"));
                record.put("modelCalls", body.path("modelCalls").asInt());
                record.put("totalTokens", body.path("totalTokens").asInt());
                record.put("elapsedMs", body.path("elapsedMs").asLong());
                record.put("estimatedCost", body.path("estimatedCost").asText());
                record.put("estimatedBudget",
                        body.path("plan").path("estimatedBudget").isNull() ? null
                                : body.path("plan").path("estimatedBudget").asText());
                record.put("sectionCount", body.path("plan").path("sections").size());
                record.put("validationErrors", toStringList(body.path("validationErrors")));
                record.put("retrievedSources", toStringList(body.path("retrievedSources")));
                String raw = body.path("rawOutput").asText("");
                record.put("rawOutput", raw.length() > 600 ? raw.substring(0, 600) + "..." : raw);
                record.put("humanJudge", "待人工评定");
            }
        } catch (Exception ex) {
            record.put("parseException", ex.getMessage());
        }
        return record;
    }

    private void printSummary(String version, List<Map<String, Object>> records) {
        long success = records.stream().filter(r -> Boolean.TRUE.equals(r.get("success"))).count();
        int tokens = records.stream().mapToInt(r -> r.get("totalTokens") == null ? 0 : (int) r.get("totalTokens")).sum();
        long cost = records.stream().filter(r -> r.get("httpStatus") != null && (int) r.get("httpStatus") != 400).count();
        System.out.println("==== " + version + " 汇总：成功 " + success + "/" + records.size()
                + "，真实模型样例 " + cost + "，总Token " + tokens);
    }

    private String textOrNull(JsonNode node, String field) {
        return node.path(field).isMissingNode() || node.path(field).isNull() ? null : node.path(field).asText();
    }

    private List<String> toStringList(JsonNode array) {
        List<String> list = new ArrayList<>();
        array.forEach(item -> list.add(item.asText()));
        return list;
    }
}
