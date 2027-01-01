package com.rahim.agentgpt.task.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rahim.agentgpt.task.dto.TaskCreateRequest;
import com.rahim.agentgpt.task.dto.TaskResponse;
import com.rahim.agentgpt.task.dto.TaskUpdateRequest;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.task.exception.TaskNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskToolTest {

    @Mock
    private TaskService taskService;

    @InjectMocks
    private TaskTool taskTool;

    @Test
    void exposesExpectedToolMetadata() {
        assertEquals("task_management", taskTool.getName());
    }

    @Test
    void createsTaskThroughTaskService() {
        TaskResponse created = sampleResponse(1L, "Build TaskTool", "Implement CRUD", TaskStatus.PENDING);
        when(taskService.createTask(any(TaskCreateRequest.class))).thenReturn(created);

        Map<String, Object> result = taskTool.execute(Map.of(
                "operation", "CREATE",
                "title", "Build TaskTool",
                "description", "Implement CRUD"
        ));

        assertEquals("CREATE", result.get("operation"));
        assertEquals("Task created successfully", result.get("message"));
        assertEquals(created, result.get("task"));
    }

    @Test
    void listsTasksThroughTaskService() {
        List<TaskResponse> tasks = List.of(
                sampleResponse(1L, "Task A", null, TaskStatus.PENDING),
                sampleResponse(2L, "Task B", null, TaskStatus.IN_PROGRESS)
        );
        when(taskService.getAllTasks()).thenReturn(tasks);

        Map<String, Object> result = taskTool.execute(Map.of("operation", "list"));

        assertEquals("LIST", result.get("operation"));
        assertEquals(2, result.get("count"));
        assertEquals(tasks, result.get("tasks"));
    }

    @Test
    void getsExistingTaskById() {
        TaskResponse task = sampleResponse(4L, "Deploy", "Run pipeline", TaskStatus.IN_PROGRESS);
        when(taskService.getTaskById(4L)).thenReturn(task);

        Map<String, Object> result = taskTool.execute(Map.of("operation", "GET", "id", 4));

        assertEquals("GET", result.get("operation"));
        assertEquals(task, result.get("task"));
    }

    @Test
    void updatesTaskThroughTaskService() {
        TaskResponse updated = sampleResponse(4L, "Deploy", "Done", TaskStatus.COMPLETED);
        when(taskService.updateTask(eq(4L), any(TaskUpdateRequest.class))).thenReturn(updated);

        Map<String, Object> result = taskTool.execute(Map.of(
                "operation", "UPDATE",
                "id", "4",
                "description", "Done",
                "status", "COMPLETED"
        ));

        assertEquals("UPDATE", result.get("operation"));
        assertEquals("Task updated successfully", result.get("message"));
        assertEquals(updated, result.get("task"));
    }

    @Test
    void deletesTaskThroughTaskService() {
        doNothing().when(taskService).deleteTask(8L);

        Map<String, Object> result = taskTool.execute(Map.of("operation", "DELETE", "id", 8L));

        verify(taskService).deleteTask(8L);
        assertEquals("DELETE", result.get("operation"));
        assertEquals(8L, result.get("deletedTaskId"));
    }

    @Test
    void throwsOnInvalidOperation() {
        assertThrows(IllegalArgumentException.class, () -> taskTool.execute(Map.of("operation", "ARCHIVE")));
        assertThrows(IllegalArgumentException.class, () -> taskTool.execute(Map.of()));
    }

    @Test
    void propagatesTaskNotFoundForNonexistentId() {
        doThrow(new TaskNotFoundException(999L)).when(taskService).getTaskById(999L);
        assertThrows(TaskNotFoundException.class, () -> taskTool.execute(Map.of("operation", "GET", "id", 999)));
    }

    @Test
    void rejectsInvalidIdAndInvalidStatus() {
        assertThrows(IllegalArgumentException.class, () -> taskTool.execute(Map.of("operation", "GET", "id", -1)));
        assertThrows(
                IllegalArgumentException.class,
                () -> taskTool.execute(Map.of("operation", "CREATE", "title", "Test", "status", "UNKNOWN"))
        );
    }

    private TaskResponse sampleResponse(Long id, String title, String description, TaskStatus status) {
        LocalDateTime now = LocalDateTime.now();
        return new TaskResponse(id, title, description, status, now, now);
    }
}
