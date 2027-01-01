package com.rahim.agentgpt.task.service;

import com.rahim.agentgpt.task.dto.TaskCreateRequest;
import com.rahim.agentgpt.task.dto.TaskResponse;
import com.rahim.agentgpt.task.dto.TaskUpdateRequest;
import com.rahim.agentgpt.task.entity.TaskPriority;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.tool.model.AgentTool;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TaskTool implements AgentTool {

    private static final String NAME = "task_management";
    private static final String DESCRIPTION =
            "Create, retrieve, update, delete, and list user tasks with priority, status, and due dates.";

    private final TaskService taskService;

    public TaskTool(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> operationProperty = new LinkedHashMap<>();
        operationProperty.put("type", "string");
        operationProperty.put("enum", List.of("CREATE", "LIST", "GET", "UPDATE", "DELETE"));
        operationProperty.put("description", "The task operation to perform.");

        Map<String, Object> titleProperty = new LinkedHashMap<>();
        titleProperty.put("type", "string");
        titleProperty.put("description", "Task title (required for CREATE, optional for UPDATE, max 200 characters).");

        Map<String, Object> descriptionProperty = new LinkedHashMap<>();
        descriptionProperty.put("type", "string");
        descriptionProperty.put("description", "Task description (optional, max 2000 characters).");

        Map<String, Object> idProperty = new LinkedHashMap<>();
        idProperty.put("type", "integer");
        idProperty.put("description", "Positive task ID (required for GET, UPDATE, and DELETE).");

        Map<String, Object> statusProperty = new LinkedHashMap<>();
        statusProperty.put("type", "string");
        statusProperty.put("enum", List.of("PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED"));
        statusProperty.put("description", "Task status (optional for CREATE, UPDATE, and LIST filtering).");

        Map<String, Object> priorityProperty = new LinkedHashMap<>();
        priorityProperty.put("type", "string");
        priorityProperty.put("enum", List.of("LOW", "MEDIUM", "HIGH"));
        priorityProperty.put("description", "Task priority (optional for CREATE, UPDATE, and LIST filtering).");

        Map<String, Object> dueDateProperty = new LinkedHashMap<>();
        dueDateProperty.put("type", "string");
        dueDateProperty.put("description", "Optional due date in ISO-8601 format (YYYY-MM-DD).");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", operationProperty);
        properties.put("title", titleProperty);
        properties.put("description", descriptionProperty);
        properties.put("id", idProperty);
        properties.put("status", statusProperty);
        properties.put("priority", priorityProperty);
        properties.put("dueDate", dueDateProperty);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("operation"));
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        String operation = extractRequiredString(input, "operation").toUpperCase(Locale.ROOT);

        return switch (operation) {
            case "CREATE" -> handleCreate(input);
            case "LIST" -> handleList(input);
            case "GET" -> handleGet(input);
            case "UPDATE" -> handleUpdate(input);
            case "DELETE" -> handleDelete(input);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + operation
                            + ". Allowed operations: CREATE, LIST, GET, UPDATE, DELETE"
            );
        };
    }

    private Map<String, Object> handleCreate(Map<String, Object> input) {
        String title = extractRequiredString(input, "title");
        String description = extractOptionalString(input, "description");
        TaskStatus status = extractOptionalStatus(input, "status");
        TaskPriority priority = extractOptionalPriority(input, "priority");
        LocalDate dueDate = extractOptionalDueDate(input, "dueDate");

        TaskResponse task = taskService.createTask(
                new TaskCreateRequest(title, description, status, priority, dueDate)
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "CREATE");
        result.put("message", "Task created successfully");
        result.put("task", task);
        return result;
    }

    private Map<String, Object> handleList(Map<String, Object> input) {
        TaskStatus status = extractOptionalStatus(input, "status");
        TaskPriority priority = extractOptionalPriority(input, "priority");
        List<TaskResponse> tasks = (status == null && priority == null)
                ? taskService.getAllTasks()
                : taskService.getFilteredTasks(status, priority);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "LIST");
        result.put("count", tasks.size());
        result.put("tasks", tasks);
        return result;
    }

    private Map<String, Object> handleGet(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        TaskResponse task = taskService.getTaskById(id);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "GET");
        result.put("task", task);
        return result;
    }

    private Map<String, Object> handleUpdate(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        String title = extractOptionalString(input, "title");
        String description = extractOptionalString(input, "description");
        TaskStatus status = extractOptionalStatus(input, "status");
        TaskPriority priority = extractOptionalPriority(input, "priority");
        LocalDate dueDate = extractOptionalDueDate(input, "dueDate");

        TaskResponse task = taskService.updateTask(
                id,
                new TaskUpdateRequest(title, description, status, priority, dueDate)
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "UPDATE");
        result.put("message", "Task updated successfully");
        result.put("task", task);
        return result;
    }

    private Map<String, Object> handleDelete(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        taskService.deleteTask(id);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "DELETE");
        result.put("deletedTaskId", id);
        result.put("message", "Task deleted successfully");
        return result;
    }

    private String extractRequiredString(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException(
                    "Input field '" + key + "' is required and must be a non-empty string"
            );
        }
        return str.trim();
    }

    private String extractOptionalString(Map<String, Object> input, String key) {
        if (!input.containsKey(key) || input.get(key) == null) {
            return null;
        }
        Object value = input.get(key);
        if (!(value instanceof String str)) {
            throw new IllegalArgumentException("Input field '" + key + "' must be a string");
        }
        return str;
    }

    private Long extractRequiredId(Map<String, Object> input) {
        Object rawId = input.get("id");
        if (rawId == null) {
            throw new IllegalArgumentException("Input field 'id' is required");
        }
        if (rawId instanceof Number number) {
            double doubleVal = number.doubleValue();
            if (doubleVal != Math.floor(doubleVal) || number.longValue() <= 0) {
                throw new IllegalArgumentException("Input field 'id' must be a positive integer");
            }
            return number.longValue();
        }
        if (rawId instanceof String str && !str.isBlank()) {
            try {
                long parsed = Long.parseLong(str.trim());
                if (parsed <= 0) {
                    throw new IllegalArgumentException("Input field 'id' must be a positive integer");
                }
                return parsed;
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Input field 'id' must be a valid positive integer");
            }
        }
        throw new IllegalArgumentException("Input field 'id' must be a positive integer");
    }

    private TaskStatus extractOptionalStatus(Map<String, Object> input, String key) {
        Object rawStatus = input.get(key);
        if (rawStatus == null) {
            return null;
        }
        if (!(rawStatus instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException(
                    "Input field '" + key + "' must be one of: PENDING, IN_PROGRESS, COMPLETED, CANCELLED"
            );
        }
        try {
            return TaskStatus.valueOf(str.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid status '" + str + "'. Allowed values: PENDING, IN_PROGRESS, COMPLETED, CANCELLED"
            );
        }
    }

    private TaskPriority extractOptionalPriority(Map<String, Object> input, String key) {
        Object rawPriority = input.get(key);
        if (rawPriority == null) {
            return null;
        }
        if (!(rawPriority instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException(
                    "Input field '" + key + "' must be one of: LOW, MEDIUM, HIGH"
            );
        }
        try {
            return TaskPriority.valueOf(str.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid priority '" + str + "'. Allowed values: LOW, MEDIUM, HIGH"
            );
        }
    }

    private LocalDate extractOptionalDueDate(Map<String, Object> input, String key) {
        Object rawDate = input.get(key);
        if (rawDate == null) {
            return null;
        }
        if (!(rawDate instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException(
                    "Input field '" + key + "' must be a date string in YYYY-MM-DD format"
            );
        }
        try {
            return LocalDate.parse(str.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid dueDate '" + str + "'. Expected YYYY-MM-DD format"
            );
        }
    }
}
