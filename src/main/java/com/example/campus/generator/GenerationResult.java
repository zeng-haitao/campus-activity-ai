package com.example.campus.generator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 一次方案生成的完整结果，含校验、用量与中间信息，供页面展示与评测记录。
 */
public class GenerationResult {

    /** 是否成功（通过校验或正常拒绝）。 */
    private boolean success;

    /** 版本：V1 直接生成 / V2 RAG 增强。 */
    private String version;

    private String caseId;

    private GeneratedPlan plan;

    private List<String> validationErrors = new ArrayList<>();

    private List<String> warnings = new ArrayList<>();

    private List<String> retrievedSources = new ArrayList<>();

    private long elapsedMs;

    private int promptTokens;

    private int completionTokens;

    private int totalTokens;

    private int modelCalls;

    private BigDecimal estimatedCost = BigDecimal.ZERO;

    /** 错误类型：INSUFFICIENT_INPUT / INVALID_INPUT / MODEL_ERROR / PARSE_ERROR / OUT_OF_SCOPE 等。 */
    private String errorType;

    /** 模型原始输出，便于失败时定位问题。 */
    private String rawOutput;

    public static GenerationResult rejected(String version, String caseId, String errorType,
                                            List<String> errors) {
        GenerationResult result = new GenerationResult();
        result.success = false;
        result.version = version;
        result.caseId = caseId;
        result.errorType = errorType;
        result.validationErrors = new ArrayList<>(errors);
        return result;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCaseId() {
        return caseId;
    }

    public void setCaseId(String caseId) {
        this.caseId = caseId;
    }

    public GeneratedPlan getPlan() {
        return plan;
    }

    public void setPlan(GeneratedPlan plan) {
        this.plan = plan;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(List<String> validationErrors) {
        this.validationErrors = validationErrors;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public List<String> getRetrievedSources() {
        return retrievedSources;
    }

    public void setRetrievedSources(List<String> retrievedSources) {
        this.retrievedSources = retrievedSources;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public void setPromptTokens(int promptTokens) {
        this.promptTokens = promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public void setCompletionTokens(int completionTokens) {
        this.completionTokens = completionTokens;
    }

    public int getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(int totalTokens) {
        this.totalTokens = totalTokens;
    }

    public int getModelCalls() {
        return modelCalls;
    }

    public void setModelCalls(int modelCalls) {
        this.modelCalls = modelCalls;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public String getRawOutput() {
        return rawOutput;
    }

    public void setRawOutput(String rawOutput) {
        this.rawOutput = rawOutput;
    }
}
