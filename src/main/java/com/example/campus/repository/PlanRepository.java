package com.example.campus.repository;

import com.example.campus.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 方案数据访问接口。
 */
public interface PlanRepository extends JpaRepository<Plan, Long> {

    List<Plan> findAllByOrderByUpdatedAtDesc();

    boolean existsByTitle(String title);
}
