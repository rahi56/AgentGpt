package com.rahim.agentgpt.task.service;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.task.dto.TaskCreateRequest;
import com.rahim.agentgpt.task.dto.TaskResponse;
import com.rahim.agentgpt.task.dto.TaskUpdateRequest;
import com.rahim.agentgpt.task.entity.Task;
import com.rahim.agentgpt.task.entity.TaskPriority;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.task.exception.TaskNotFoundException;
import com.rahim.agentgpt.task.repository.TaskRepository;
import com.rahim.agentgpt.user.entity.User;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final TaskRepository taskRepository;
    private final CurrentUserProvider currentUserProvider;

    public TaskService(TaskRepository taskRepository, CurrentUserProvider currentUserProvider) {
        this.taskRepository = taskRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public TaskResponse createTask(TaskCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Task creation request must not be null");
        }
        User user = currentUserProvider.getCurrentUser();
        String title = validateTitle(request.title());
        String description = validateDescription(request.description());
        TaskStatus status = request.status() != null ? request.status() : TaskStatus.PENDING;
        TaskPriority priority = request.priority() != null ? request.priority() : TaskPriority.MEDIUM;

        Task task = new Task(user, title, description, status, priority, request.dueDate());
        Task saved = taskRepository.save(task);
        return TaskResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        Long userId = currentUserProvider.getCurrentUserId();
        return taskRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getFilteredTasks(TaskStatus status, TaskPriority priority) {
        Long userId = currentUserProvider.getCurrentUserId();
        Page<Task> page = taskRepository.findFilteredByUser(userId, status, priority, null, Pageable.unpaged());
        return page.getContent().stream().map(TaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksPage(TaskStatus status, TaskPriority priority, String search, Pageable pageable) {
        Long userId = currentUserProvider.getCurrentUserId();
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return taskRepository.findFilteredByUser(userId, status, priority, normalizedSearch, pageable)
                .map(TaskResponse::from);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Task task = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse updateTask(Long id, TaskUpdateRequest request) {
        validateId(id);
        if (request == null) {
            throw new IllegalArgumentException("Task update request must not be null");
        }
        Long userId = currentUserProvider.getCurrentUserId();
        Task task = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TaskNotFoundException(id));

        if (request.title() != null) {
            task.setTitle(validateTitle(request.title()));
        }
        if (request.description() != null) {
            task.setDescription(validateDescription(request.description()));
        }
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }

        Task updated = taskRepository.save(task);
        return TaskResponse.from(updated);
    }

    @Transactional
    public void deleteTask(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Task task = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TaskNotFoundException(id));
        taskRepository.delete(task);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Task id must be a positive number");
        }
    }

    private String validateTitle(String rawTitle) {
        if (rawTitle == null || rawTitle.isBlank()) {
            throw new IllegalArgumentException("Task title is required");
        }
        String trimmed = rawTitle.trim();
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException(
                    "Task title must not exceed " + MAX_TITLE_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    private String validateDescription(String rawDescription) {
        if (rawDescription == null) {
            return null;
        }
        String trimmed = rawDescription.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Task description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters"
            );
        }
        return trimmed;
    }
}
