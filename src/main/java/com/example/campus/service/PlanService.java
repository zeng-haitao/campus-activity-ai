package com.example.campus.service;

import com.example.campus.dto.PlanRequest;
import com.example.campus.dto.PlanResponse;
import com.example.campus.dto.SectionResponse;
import com.example.campus.entity.Plan;
import com.example.campus.entity.PlanSection;
import com.example.campus.entity.PlanStatus;
import com.example.campus.exception.DuplicatePlanException;
import com.example.campus.exception.ResourceNotFoundException;
import com.example.campus.repository.PlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 活动方案业务逻辑。
 */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);

    private final PlanRepository planRepository;

    public PlanService(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    /**
     * 创建并保存一条活动方案。
     */
    @Transactional
    public PlanResponse create(PlanRequest request) {
        if (planRepository.existsByTitle(request.getTitle())) {
            throw new DuplicatePlanException("活动主题已存在: " + request.getTitle());
        }
        Plan plan = new Plan();
        plan.setActivityType(request.getActivityType());
        plan.setTitle(request.getTitle());
        plan.setParticipantCount(request.getParticipantCount());
        plan.setDurationMinutes(request.getDurationMinutes());
        plan.setBudgetLimit(request.getBudgetLimit());
        plan.setLocation(request.getLocation());
        plan.setSpecialRequirement(request.getSpecialRequirement());
        plan.setStatus(PlanStatus.DRAFT);
        LocalDateTime now = LocalDateTime.now();
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);

        Plan saved = planRepository.save(plan);
        log.info("创建活动方案成功 id={} title={}", saved.getId(), saved.getTitle());
        return toResponse(saved);
    }

    /**
     * 查询全部方案，按更新时间倒序。
     */
    @Transactional(readOnly = true)
    public List<PlanResponse> findAll() {
        return planRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * 按主键查询方案详情。
     */
    @Transactional(readOnly = true)
    public PlanResponse findById(Long id) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("活动方案不存在, id=" + id));
        return toResponse(plan);
    }

    /**
     * 编辑更新已有方案。
     */
    @Transactional
    public PlanResponse update(Long id, PlanRequest request) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("活动方案不存在, id=" + id));
        if (!plan.getTitle().equals(request.getTitle())
                && planRepository.existsByTitle(request.getTitle())) {
            throw new DuplicatePlanException("活动主题已存在: " + request.getTitle());
        }
        plan.setActivityType(request.getActivityType());
        plan.setTitle(request.getTitle());
        plan.setParticipantCount(request.getParticipantCount());
        plan.setDurationMinutes(request.getDurationMinutes());
        plan.setBudgetLimit(request.getBudgetLimit());
        plan.setLocation(request.getLocation());
        plan.setSpecialRequirement(request.getSpecialRequirement());
        plan.setUpdatedAt(LocalDateTime.now());

        Plan updated = planRepository.save(plan);
        log.info("更新活动方案成功 id={} title={}", updated.getId(), updated.getTitle());
        return toResponse(updated);
    }

    /**
     * 确认活动方案，状态由 GENERATED 转为 CONFIRMED。
     */
    @Transactional
    public PlanResponse confirm(Long id) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("活动方案不存在, id=" + id));
        plan.setStatus(PlanStatus.CONFIRMED);
        plan.setUpdatedAt(LocalDateTime.now());
        Plan updated = planRepository.save(plan);
        log.info("确认活动方案成功 id={}", id);
        return toResponse(updated);
    }

    /**
     * 实体转响应对象。
     */
    private PlanResponse toResponse(Plan plan) {
        PlanResponse response = new PlanResponse();
        response.setId(plan.getId());
        response.setActivityType(plan.getActivityType());
        response.setTitle(plan.getTitle());
        response.setParticipantCount(plan.getParticipantCount());
        response.setDurationMinutes(plan.getDurationMinutes());
        response.setBudgetLimit(plan.getBudgetLimit());
        response.setLocation(plan.getLocation());
        response.setSpecialRequirement(plan.getSpecialRequirement());
        response.setStatus(plan.getStatus() == null ? null : plan.getStatus().name());
        response.setCreatedAt(plan.getCreatedAt());
        response.setUpdatedAt(plan.getUpdatedAt());
        for (PlanSection section : plan.getSections()) {
            response.getSections().add(new SectionResponse(section.getSectionType(), section.getContent()));
        }
        return response;
    }
}
