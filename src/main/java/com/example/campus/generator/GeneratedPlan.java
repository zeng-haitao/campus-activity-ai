package com.example.campus.generator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 模型生成的结构化活动方案。
 */
public class GeneratedPlan {

    private String title;

    private List<GeneratedSection> sections = new ArrayList<>();

    private BigDecimal estimatedBudget;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<GeneratedSection> getSections() {
        return sections;
    }

    public void setSections(List<GeneratedSection> sections) {
        this.sections = sections;
    }

    public BigDecimal getEstimatedBudget() {
        return estimatedBudget;
    }

    public void setEstimatedBudget(BigDecimal estimatedBudget) {
        this.estimatedBudget = estimatedBudget;
    }
}
