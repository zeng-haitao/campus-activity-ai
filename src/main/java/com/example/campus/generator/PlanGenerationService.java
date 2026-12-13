package com.example.campus.generator;

import com.example.campus.ai.ChatResponse;
import com.example.campus.ai.LlmCallException;
import com.example.campus.ai.LlmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 核心 AI 能力编排（初版 V1）：输入—模型生成—解析—校验，形成端到端主链路。
 */
@Service
public class PlanGenerationService {

    private static final Logger log = LoggerFactory.getLogger(PlanGenerationService.class);

    public static final String V1 = "V1";

    private final LlmClient llmClient;
    private final PlanOutputParser parser;
    private final GenerationValidator validator;
    private final GeneratorProperties properties;

    public PlanGenerationService(LlmClient llmClient, PlanOutputParser parser,
                                 GenerationValidator validator, GeneratorProperties properties) {
        this.llmClient = llmClient;
        this.parser = parser;
        this.validator = validator;
        this.properties = properties;
    }

    public GenerationResult generate(GenerationInput input, String version, String caseId) {
        long start = System.currentTimeMillis();
        GenerationResult result = new GenerationResult();
        result.setVersion(V1);
        result.setCaseId(caseId);

        String systemPrompt = GeneratorPrompt.systemV1();
        String userMessage = GeneratorPrompt.userMessage(input);

        try {
            ChatResponse response = llmClient.chatResponse(
                    systemPrompt, userMessage, properties.getTemperature());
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
            List<String> errors = validator.validate(plan, input, properties.getRequiredSections());
            result.setPlan(plan);
            if (errors.isEmpty()) {
                result.setSuccess(true);
                result.setValidationErrors(new ArrayList<>());
            } else {
                result.setSuccess(false);
                result.setErrorType("VALIDATION_FAILED");
                result.setValidationErrors(errors);
            }
            result.setElapsedMs(System.currentTimeMillis() - start);
            log.info("方案生成完成 version=V1 case={} success={} 耗时={}ms",
                    caseId, result.isSuccess(), result.getElapsedMs());
            return result;
        } catch (LlmCallException ex) {
            result.setSuccess(false);
            result.setErrorType(ex.getMessage().contains("解析") ? "PARSE_ERROR" : "MODEL_ERROR");
            result.getValidationErrors().add(ex.getMessage());
            result.setElapsedMs(System.currentTimeMillis() - start);
            log.warn("方案生成失败 case={} reason={}", caseId, ex.getMessage());
            return result;
        } finally {
            result.setEstimatedCost(computeCost(result));
        }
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
}
