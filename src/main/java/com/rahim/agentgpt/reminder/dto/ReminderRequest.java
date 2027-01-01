package com.rahim.agentgpt.reminder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record ReminderRequest(
        @NotBlank(message = "Reminder title is required")
        @Size(max = 200, message = "Reminder title must not exceed 200 characters")
        String title,

        @Size(max = 2000, message = "Reminder description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Reminder date/time is required")
        LocalDateTime reminderDateTime
) {
}
