package com.rahim.agentgpt.approval.repository;

import com.rahim.agentgpt.approval.entity.ApprovalRequest;
import com.rahim.agentgpt.approval.entity.ApprovalStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, Long> {

    List<ApprovalRequest> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, ApprovalStatus status);

    Optional<ApprovalRequest> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndStatusAndExpiresAtAfter(Long userId, ApprovalStatus status, LocalDateTime now);
}
