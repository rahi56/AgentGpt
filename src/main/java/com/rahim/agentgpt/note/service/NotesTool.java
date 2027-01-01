package com.rahim.agentgpt.note.service;

import com.rahim.agentgpt.note.dto.NoteRequest;
import com.rahim.agentgpt.note.dto.NoteResponse;
import com.rahim.agentgpt.tool.model.AgentTool;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Persistent personal notes tool scoped strictly to the authenticated user via NoteService.
 */
@Component
public class NotesTool implements AgentTool {

    private static final String NAME = "notes_tool";
    private static final String DESCRIPTION =
            "Create, list, retrieve, update, and delete personal notes for the authenticated user.";

    private final NoteService noteService;

    public NotesTool(NoteService noteService) {
        this.noteService = noteService;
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
        opProp.put("enum", List.of("CREATE", "LIST", "GET", "UPDATE", "DELETE"));
        opProp.put("description", "The note operation to perform.");

        Map<String, Object> idProp = new LinkedHashMap<>();
        idProp.put("type", "integer");
        idProp.put("description", "Note ID (required for GET, UPDATE, DELETE).");

        Map<String, Object> titleProp = new LinkedHashMap<>();
        titleProp.put("type", "string");
        titleProp.put("description", "Note title (required for CREATE, optional for UPDATE, max 200 characters).");

        Map<String, Object> contentProp = new LinkedHashMap<>();
        contentProp.put("type", "string");
        contentProp.put("description", "Note content (required for CREATE, optional for UPDATE, max 10000 characters).");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("id", idProp);
        properties.put("title", titleProp);
        properties.put("content", contentProp);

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
            case "UPDATE" -> handleUpdate(input);
            case "DELETE" -> handleDelete(input);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + operation + ". Allowed: CREATE, LIST, GET, UPDATE, DELETE"
            );
        };
    }

    private Map<String, Object> handleCreate(Map<String, Object> input) {
        String title = extractRequiredString(input, "title");
        String content = extractRequiredString(input, "content");
        NoteResponse created = noteService.createNote(new NoteRequest(title, content));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "CREATE");
        result.put("message", "Note created successfully");
        result.put("note", created);
        return result;
    }

    private Map<String, Object> handleList() {
        List<NoteResponse> notes = noteService.listNotes();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "LIST");
        result.put("count", notes.size());
        result.put("notes", notes);
        return result;
    }

    private Map<String, Object> handleGet(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        NoteResponse note = noteService.getNoteById(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "GET");
        result.put("note", note);
        return result;
    }

    private Map<String, Object> handleUpdate(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        String title = extractOptionalString(input, "title");
        String content = extractOptionalString(input, "content");
        if (title == null && content == null) {
            throw new IllegalArgumentException("At least one of 'title' or 'content' must be provided for UPDATE");
        }
        NoteResponse updated = noteService.updateNote(id, title, content);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "UPDATE");
        result.put("message", "Note updated successfully");
        result.put("note", updated);
        return result;
    }

    private Map<String, Object> handleDelete(Map<String, Object> input) {
        Long id = extractRequiredId(input);
        noteService.deleteNote(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "DELETE");
        result.put("deletedNoteId", id);
        result.put("message", "Note deleted successfully");
        return result;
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
