package com.example.campus.generator;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 核心 AI 能力（活动方案生成）集中配置，模型、Prompt 相关参数与价格统一在此管理。
 */
@Component
@ConfigurationProperties(prefix = "generator")
public class GeneratorProperties {

    /** 生成温度，越低越稳定。 */
    private double temperature = 0.3;

    /** 修订版检索知识片段数量。 */
    private int topK = 3;

    /** 校验失败后让模型修正的最大次数。 */
    private int maxFixAttempts = 1;

    /** 完整方案必须包含的分节。 */
    private List<String> requiredSections = Arrays.asList(
            "活动目标", "流程安排", "物资清单", "预算明细", "人员分工", "风险预案");

    /** DeepSeek 输入单价（元/百万 Token，缓存未命中价，用于费用估算）。 */
    private double inputPricePerMillion = 2.0;

    /** DeepSeek 输出单价（元/百万 Token，用于费用估算）。 */
    private double outputPricePerMillion = 8.0;

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public int getMaxFixAttempts() {
        return maxFixAttempts;
    }

    public void setMaxFixAttempts(int maxFixAttempts) {
        this.maxFixAttempts = maxFixAttempts;
    }

    public List<String> getRequiredSections() {
        return requiredSections;
    }

    public void setRequiredSections(List<String> requiredSections) {
        this.requiredSections = requiredSections;
    }

    public double getInputPricePerMillion() {
        return inputPricePerMillion;
    }

    public void setInputPricePerMillion(double inputPricePerMillion) {
        this.inputPricePerMillion = inputPricePerMillion;
    }

    public double getOutputPricePerMillion() {
        return outputPricePerMillion;
    }

    public void setOutputPricePerMillion(double outputPricePerMillion) {
        this.outputPricePerMillion = outputPricePerMillion;
    }
}
