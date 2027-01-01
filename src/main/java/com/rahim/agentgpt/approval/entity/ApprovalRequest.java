package com.rahim.agentgpt.approval.entity;

import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "approval_requests")
public class ApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    private Conversation conversation;

    @Column(name = "tool_name", nullable = false, length = 120)
    private String toolName;

    @Lob
    @Column(name = "input_arguments_json", nullable = false, columnDefinition = "LONGTEXT")
    private String inputArgumentsJson;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "tool_call_id", length = 120)
    private String toolCallId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApprovalStatus status = ApprovalStatus.PENDING;

    @Lob
    @Column(name = "execution_result_json", columnDefinition = "LONGTEXT")
    private String executionResultJson;

    @Column(name = "decision_note", length = 500)
    private String decisionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    public ApprovalRequest() {
    }

    public ApprovalRequest(
            User user,
            Conversation conversation,
            String toolName,
            String inputArgumentsJson,
            String reason,
            String toolCallId,
            LocalDateTime expiresAt
    ) {
        this.user = user;
        this.conversation = conversation;
        this.toolName = toolName;
        this.inputArgumentsJson = inputArgumentsJson;
        this.reason = reason;
        this.toolCallId = toolCallId;
        this.status = ApprovalStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public boolean isExpired(LocalDateTime now) {
        return status == ApprovalStatus.PENDING && expiresAt != null && expiresAt.isBefore(now);
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public String getToolName() {
        return toolName;
    }

    public String getInputArgumentsJson() {
        return inputArgumentsJson;
    }

    public String getReason() {
        return reason;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public ApprovalStatus getStatus() {
        return status;
    }

    public void setStatus(ApprovalStatus status) {
        this.status = status;
    }

    public String getExecutionResultJson() {
        return executionResultJson;
    }

    public void setExecutionResultJson(String executionResultJson) {
        this.executionResultJson = executionResultJson;
    }

    public String getDecisionNote() {
        return decisionNote;
    }

    public void setDecisionNote(String decisionNote) {
        this.decisionNote = decisionNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }
}
