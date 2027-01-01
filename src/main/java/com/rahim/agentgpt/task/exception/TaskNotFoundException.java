package com.rahim.agentgpt.task.exception;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;

public class TaskNotFoundException extends ResourceNotFoundException {

    public TaskNotFoundException(Long taskId) {
        super("Task not found with id: " + taskId);
    }
}
