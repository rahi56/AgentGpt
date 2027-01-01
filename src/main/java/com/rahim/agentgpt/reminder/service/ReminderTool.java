package com.rahim.agentgpt.reminder.service;

import com.rahim.agentgpt.reminder.dto.ReminderRequest;
import com.rahim.agentgpt.reminder.dto.ReminderResponse;
import com.rahim.agentgpt.tool.model.AgentTool;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Persistent reminder tool scoped to the authenticated user.
 * Stores reminders in MySQL; does not send push/email notifications.
 */
@Component
public class ReminderTool implements AgentTool {

    private static final String NAME = "reminder_tool";
    private static final String DESCRIPTION =
            "Create, list, retrieve, and delete reminders stored in the database. Note: storing a reminder does not send external notifications.";

    private final ReminderService reminderService;

    public ReminderTool(ReminderService reminderService) {
        this.reminderService = reminderService;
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
        Map<String, Object> opProp = new LinkedHashMap<>();
        opProp.put("type", "string");
        opProp.put("enum", List.of("CREATE", "LIST", "GET", "DELETE"));
        opProp.put("description", "Reminder operation to perform.");

        Map<String, Object> idProp = new LinkedHashMap<>();
        idProp.put("type", "integer");
        idProp.put("description", "Reminder ID (required for GET and DELETE).");

        Map<String, Object> titleProp = new LinkedHashMap<>();
        titleProp.put("type", "string");
        titleProp.put("description", "Reminder title (required for CREATE, max 200 characters).");

        Map<String, Object> descriptionProp = new LinkedHashMap<>();
        descriptionProp.put("type", "string");
        descriptionProp.put("description", "Optional reminder description (max 2000 characters).");

        Map<String, Object> dateTimeProp = new LinkedHashMap<>();
        dateTimeProp.put("type", "string");
        dateTimeProp.put("description", "Future reminder date/time in ISO-8601 format, e.g. '2027-01-02T09:30:00'.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("id", idProp);
        properties.put("title", titleProp);
        properties.put("description", descriptionProp);
        properties.put("reminderDateTime", dateTimeProp);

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
            case "LIST" -> handleList();
            case "GET" -> handleGet(input);
            case "DELETE" -> handleDelete(input);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + operation + ". Allowed: CREATE, LIST, GET, DELETE"
            );
        };
    }

    private Map<String, Object> handleCreate(Map<String, Object> input) {
        String title = extractRequiredString(input, "title");
        String description = extractOptionalString(input, "description");
        LocalDateTime reminderDateTime = parseFutureDateTime(extractRequiredString(input, "reminderDateTime"));

        ReminderResponse created = reminderService.createReminder(
                new ReminderRequest(title, description, reminderDateTime)
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "CREATE");
        result.put("message", "Reminder saved in database. No external notification has been sent.");
        result.put("notificationSent", false);
        result.put("reminder", created);
        return result;
    }

    private Map<String, Object> handleList() {
        List<ReminderResponse> reminders = reminderService.listReminders();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "LIST");
        result.put("count", reminders.size());
        result.put("reminders", reminders);
        return result;
    }

    private Map<String, Object> handleGet(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        ReminderResponse reminder = reminderService.getReminderById(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "GET");
        result.put("reminder", reminder);
        return result;
    }

    private Map<String, Object> handleDelete(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        reminderService.deleteReminder(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "DELETE");
        result.put("deletedReminderId", id);
        result.put("message", "Reminder deleted successfully");
        return result;
    }

    private LocalDateTime parseFutureDateTime(String raw) {
        try {
            return LocalDateTime.parse(raw);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException(
                    "Invalid reminderDateTime '" + raw + "'. Expected ISO-8601 format like 2027-01-02T09:30:00"
            );
        }
    }

    private String extractRequiredString(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException("Input field '" + key + "' is required and must be a non-empty string");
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
        if (rawId instanceof Number number) {
            double dv = number.doubleValue();
            if (dv != Math.floor(dv) || number.longValue() <= 0) {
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
        throw new IllegalArgumentException("Input field 'id' is required and must be a positive integer");
    }
}
