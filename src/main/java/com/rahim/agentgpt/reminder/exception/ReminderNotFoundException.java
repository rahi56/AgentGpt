package com.rahim.agentgpt.reminder.exception;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;

public class ReminderNotFoundException extends ResourceNotFoundException {

    public ReminderNotFoundException(Long id) {
        super("Reminder not found with id: " + id);
    }
}
