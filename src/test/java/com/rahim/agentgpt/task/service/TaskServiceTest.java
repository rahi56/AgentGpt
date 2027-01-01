package com.rahim.agentgpt.task.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.task.dto.TaskCreateRequest;
import com.rahim.agentgpt.task.dto.TaskResponse;
import com.rahim.agentgpt.task.dto.TaskUpdateRequest;
import com.rahim.agentgpt.task.entity.Task;
import com.rahim.agentgpt.task.entity.TaskPriority;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.task.exception.TaskNotFoundException;
import com.rahim.agentgpt.task.repository.TaskRepository;
import com.rahim.agentgpt.user.entity.Role;
import com.rahim.agentgpt.user.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private TaskService taskService;

    private User currentUser;

    @BeforeEach
    void setUp() {
        currentUser = new User("Rahim", "rahim@example.com", "hash", Role.USER);
        currentUser.setId(10L);
        lenient().when(currentUserProvider.getCurrentUserId()).thenReturn(10L);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(currentUser);
    }

    @Test
    void createsTaskWithDefaultPendingStatusAndMediumPriority() {
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            saved.setUpdatedAt(LocalDateTime.now());
            return saved;
        });

        TaskResponse response = taskService.createTask(
                new TaskCreateRequest("  Write documentation  ", "  Add Postman examples  ", null)
        );

        assertEquals(1L, response.id());
        assertEquals("Write documentation", response.title());
        assertEquals("Add Postman examples", response.description());
        assertEquals(TaskStatus.PENDING, response.status());
        assertEquals(TaskPriority.MEDIUM, response.priority());
    }

    @Test
    void listsAllTasksForCurrentUser() {
        Task first = buildTask(1L, "Task 1", "Desc 1", TaskStatus.PENDING);
        Task second = buildTask(2L, "Task 2", "Desc 2", TaskStatus.COMPLETED);
        when(taskRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(first, second));

        List<TaskResponse> tasks = taskService.getAllTasks();

        assertEquals(2, tasks.size());
        assertEquals("Task 1", tasks.get(0).title());
        assertEquals("Task 2", tasks.get(1).title());
    }

    @Test
    void retrievesExistingTaskById() {
        Task task = buildTask(5L, "Review PR", "Check unit tests", TaskStatus.IN_PROGRESS);
        when(taskRepository.findByIdAndUserId(5L, 10L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.getTaskById(5L);

        assertEquals(5L, response.id());
        assertEquals("Review PR", response.title());
        assertEquals(TaskStatus.IN_PROGRESS, response.status());
    }

    @Test
    void throwsWhenRetrievingNonexistentOrOtherUsersTask() {
        when(taskRepository.findByIdAndUserId(99L, 10L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.getTaskById(99L));
    }

    @Test
    void updatesExistingTask() {
        Task existing = buildTask(3L, "Old title", "Old desc", TaskStatus.PENDING);
        when(taskRepository.findByIdAndUserId(3L, 10L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(existing)).thenReturn(existing);

        TaskResponse updated = taskService.updateTask(
                3L,
                new TaskUpdateRequest("New title", null, TaskStatus.COMPLETED, TaskPriority.HIGH, null)
        );

        assertEquals("New title", updated.title());
        assertEquals("Old desc", updated.description());
        assertEquals(TaskStatus.COMPLETED, updated.status());
        assertEquals(TaskPriority.HIGH, updated.priority());
    }

    @Test
    void throwsWhenUpdatingNonexistentTask() {
        when(taskRepository.findByIdAndUserId(42L, 10L)).thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> taskService.updateTask(42L, new TaskUpdateRequest("Title", null, null))
        );
    }

    @Test
    void deletesExistingTask() {
        Task existing = buildTask(7L, "Temp task", null, TaskStatus.PENDING);
        when(taskRepository.findByIdAndUserId(7L, 10L)).thenReturn(Optional.of(existing));

        taskService.deleteTask(7L);

        verify(taskRepository).delete(existing);
    }

    @Test
    void throwsWhenDeletingNonexistentTask() {
        when(taskRepository.findByIdAndUserId(100L, 10L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.deleteTask(100L));
    }

    private Task buildTask(Long id, String title, String description, TaskStatus status) {
        Task task = new Task(currentUser, title, description, status, TaskPriority.MEDIUM, null);
        task.setId(id);
        LocalDateTime now = LocalDateTime.now();
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        return task;
    }
}
