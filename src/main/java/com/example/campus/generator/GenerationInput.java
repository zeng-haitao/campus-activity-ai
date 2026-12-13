package com.example.campus.generator;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 活动方案生成输入，对应学生干部填写的活动表单。
 */
public class GenerationInput {

    @NotBlank(message = "活动类型不能为空")
    @Size(max = 50, message = "活动类型最长50个字符")
    private String activityType;

    @NotBlank(message = "活动主题不能为空")
    @Size(max = 100, message = "活动主题最长100个字符")
    private String title;

    @NotNull(message = "参与人数不能为空")
    @Min(value = 1, message = "参与人数至少为1")
    private Integer participantCount;

    @NotNull(message = "活动时长不能为空")
    @Min(value = 1, message = "活动时长至少为1分钟")
    private Integer durationMinutes;

    @NotNull(message = "预算上限不能为空")
    @DecimalMin(value = "0.0", message = "预算不能为负数")
    private BigDecimal budgetLimit;

    @Size(max = 100, message = "活动地点最长100个字符")
    private String location;

    @Size(max = 500, message = "特殊要求最长500个字符")
    private String specialRequirement;

    public String getActivityType() {
        return activityType;
    }

    public void setActivityType(String activityType) {
        this.activityType = activityType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getParticipantCount() {
        return participantCount;
    }

    public void setParticipantCount(Integer participantCount) {
        this.participantCount = participantCount;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public BigDecimal getBudgetLimit() {
        return budgetLimit;
    }

    public void setBudgetLimit(BigDecimal budgetLimit) {
        this.budgetLimit = budgetLimit;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getSpecialRequirement() {
        return specialRequirement;
    }

    public void setSpecialRequirement(String specialRequirement) {
        this.specialRequirement = specialRequirement;
    }
}
