package com.example.campus.repository;

import com.example.campus.entity.AgentNote;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 统计备注数据访问接口。
 */
public interface AgentNoteRepository extends JpaRepository<AgentNote, Long> {
}
