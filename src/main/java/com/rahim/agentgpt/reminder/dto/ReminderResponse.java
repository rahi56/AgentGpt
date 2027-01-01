package com.rahim.agentgpt.reminder.dto;

import com.rahim.agentgpt.reminder.entity.Reminder;
import com.rahim.agentgpt.reminder.entity.ReminderStatus;
import java.time.LocalDateTime;

public record ReminderResponse(
        Long id,
        String title,
        String description,
        LocalDateTime reminderDateTime,
        ReminderStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ReminderResponse from(Reminder reminder) {
        return new ReminderResponse(
                reminder.getId(),
                reminder.getTitle(),
                reminder.getDescription(),
                reminder.getReminderDateTime(),
                reminder.getStatus(),
                reminder.getCreatedAt(),
                reminder.getUpdatedAt()
        );
    }
}
