package com.example.campus.generator;

import com.example.campus.ai.ChatResponse;
import com.example.campus.ai.LlmCallException;
import com.example.campus.ai.LlmClient;
import com.example.campus.rag.ScoredChunk;
import com.example.campus.rag.TfidfRetriever;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 核心 AI 能力编排：输入—（检索）—模型生成—解析—校验—（修正），形成端到端主链路。
 */
@Service
public class PlanGenerationService {

    private static final Logger log = LoggerFactory.getLogger(PlanGenerationService.class);

    public static final String V1 = "V1";
    public static final String V2 = "V2";

    private final LlmClient llmClient;
    private final TfidfRetriever retriever;
    private final PlanOutputParser parser;
    private final GenerationValidator validator;
    private final GeneratorProperties properties;

    public PlanGenerationService(LlmClient llmClient, TfidfRetriever retriever,
                                 PlanOutputParser parser, GenerationValidator validator,
                                 GeneratorProperties properties) {
        this.llmClient = llmClient;
        this.retriever = retriever;
        this.parser = parser;
        this.validator = validator;
        this.properties = properties;
    }

    public GenerationResult generate(GenerationInput input, String version, String caseId) {
        long start = System.currentTimeMillis();
        GenerationResult result = new GenerationResult();
        result.setVersion(version);
        result.setCaseId(caseId);

        String systemPrompt;
        String userMessage;
        if (V2.equals(version)) {
            List<ScoredChunk> retrieved = retrieveKnowledge(input);
            result.setRetrievedSources(retrieved.stream()
                    .map(s -> s.getChunk().getSource() + "（" + s.getChunk().getSection()
                            + "，相关度 " + round(s.getScore()) + "）")
                    .collect(Collectors.toList()));
            systemPrompt = GeneratorPrompt.systemV2();
            userMessage = GeneratorPrompt.userMessageWithKnowledge(input, retrieved);
        } else {
            systemPrompt = GeneratorPrompt.systemV1();
            userMessage = GeneratorPrompt.userMessage(input);
        }

        int maxAttempts = V2.equals(version) ? properties.getMaxFixAttempts() + 1 : 1;
        List<String> errors = new ArrayList<>();
        String nextUserMessage = userMessage;

        try {
            for (int attempt = 0; attempt < maxAttempts; attempt++) {
                ChatResponse response = llmClient.chatResponse(
                        systemPrompt, nextUserMessage, properties.getTemperature());
                accumulateUsage(result, response);
                result.setModelCalls(result.getModelCalls() + 1);

                String raw = response.getChoices().get(0).getMessage().getContent();
                result.setRawOutput(raw);

                if (parser.isRefusal(raw)) {
                    result.setSuccess(false);
                    result.setErrorType("OUT_OF_SCOPE");
                    result.getValidationErrors().add("模型拒绝：活动不在校园活动范围内");
                    result.setElapsedMs(System.currentTimeMillis() - start);
                    return result;
                }

                GeneratedPlan plan = parser.parse(raw);
                errors = validator.validate(plan, input, properties.getRequiredSections());
                if (errors.isEmpty()) {
                    result.setSuccess(true);
                    result.setPlan(plan);
                    result.setValidationErrors(new ArrayList<>());
                    result.setElapsedMs(System.currentTimeMillis() - start);
                    log.info("方案生成成功 version={} case={} 调用次数={} 耗时={}ms",
                            version, caseId, result.getModelCalls(), result.getElapsedMs());
                    return result;
                }
                result.setPlan(plan);
                if (attempt < maxAttempts - 1) {
                    nextUserMessage = GeneratorPrompt.fixMessage(errors);
                    log.warn("方案校验失败，触发修正 attempt={} case={}", attempt + 1, caseId);
                }
            }
            result.setSuccess(false);
            result.setErrorType("VALIDATION_FAILED");
            result.setValidationErrors(errors);
            result.setElapsedMs(System.currentTimeMillis() - start);
            return result;
        } catch (LlmCallException ex) {
            result.setSuccess(false);
            result.setErrorType(ex.getMessage().contains("解析") ? "PARSE_ERROR" : "MODEL_ERROR");
            result.getValidationErrors().add(ex.getMessage());
            result.setElapsedMs(System.currentTimeMillis() - start);
            log.warn("方案生成失败 version={} case={} reason={}", version, caseId, ex.getMessage());
            return result;
        } finally {
            result.setEstimatedCost(computeCost(result));
        }
    }

    private List<ScoredChunk> retrieveKnowledge(GenerationInput input) {
        String query = input.getActivityType() + " " + input.getTitle() + " "
                + (input.getSpecialRequirement() == null ? "" : input.getSpecialRequirement());
        List<ScoredChunk> retrieved = retriever.search(query, properties.getTopK());
        if (retrieved.isEmpty()) {
            log.warn("修订版未检索到相关知识 case={}", input.getTitle());
        }
        return retrieved;
    }

    private void accumulateUsage(GenerationResult result, ChatResponse response) {
        if (response.getUsage() == null) {
            return;
        }
        ChatResponse.Usage usage = response.getUsage();
        result.setPromptTokens(result.getPromptTokens() + nz(usage.getPromptTokens()));
        result.setCompletionTokens(result.getCompletionTokens() + nz(usage.getCompletionTokens()));
        result.setTotalTokens(result.getTotalTokens() + nz(usage.getTotalTokens()));
    }

    private BigDecimal computeCost(GenerationResult result) {
        BigDecimal inputCost = BigDecimal.valueOf(result.getPromptTokens())
                .multiply(BigDecimal.valueOf(properties.getInputPricePerMillion()))
                .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);
        BigDecimal outputCost = BigDecimal.valueOf(result.getCompletionTokens())
                .multiply(BigDecimal.valueOf(properties.getOutputPricePerMillion()))
                .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);
        return inputCost.add(outputCost).setScale(6, RoundingMode.HALF_UP);
    }

    private int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }
}
