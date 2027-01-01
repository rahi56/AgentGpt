package com.rahim.agentgpt.execution.repository;

import com.rahim.agentgpt.execution.entity.ToolExecution;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToolExecutionRepository extends JpaRepository<ToolExecution, Long> {

    Page<ToolExecution> findByUserIdOrderByStartedAtDesc(Long userId, Pageable pageable);

    Optional<ToolExecution> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
