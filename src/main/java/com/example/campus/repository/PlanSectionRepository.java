package com.example.campus.repository;

import com.example.campus.entity.PlanSection;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 方案分节数据访问接口。
 */
public interface PlanSectionRepository extends JpaRepository<PlanSection, Long> {
}
