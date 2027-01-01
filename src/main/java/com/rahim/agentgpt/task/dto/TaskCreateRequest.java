package com.rahim.agentgpt.task.dto;

import com.rahim.agentgpt.task.entity.TaskPriority;
import com.rahim.agentgpt.task.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record TaskCreateRequest(
        @NotBlank(message = "Task title is required")
        @Size(max = 200, message = "Task title must not exceed 200 characters")
        String title,

        @Size(max = 2000, message = "Task description must not exceed 2000 characters")
        String description,

        TaskStatus status,
        TaskPriority priority,
        LocalDate dueDate
) {
    public TaskCreateRequest(String title, String description, TaskStatus status) {
        this(title, description, status, null, null);
    }
}
