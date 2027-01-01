package com.rahim.agentgpt.execution.entity;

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
@Table(name = "tool_executions")
public class ToolExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "tool_name", nullable = false, length = 120)
    private String toolName;

    @Lob
    @Column(name = "input_parameters", columnDefinition = "LONGTEXT")
    private String inputParameters;

    @Lob
    @Column(name = "output_result", columnDefinition = "LONGTEXT")
    private String outputResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExecutionStatus status;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public ToolExecution() {
    }

    public ToolExecution(
            Conversation conversation,
            User user,
            String toolName,
            String inputParameters,
            ExecutionStatus status
    ) {
        this.conversation = conversation;
        this.user = user;
        this.toolName = toolName;
        this.inputParameters = inputParameters;
        this.status = status;
        this.startedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
    }

    public void markCompleted(ExecutionStatus status, String outputResult, String errorMessage, long durationMs) {
        this.status = status;
        this.outputResult = outputResult;
        this.errorMessage = errorMessage;
        this.durationMs = durationMs;
        this.completedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public User getUser() {
        return user;
    }

    public String getToolName() {
        return toolName;
    }

    public String getInputParameters() {
        return inputParameters;
    }

    public String getOutputResult() {
        return outputResult;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
