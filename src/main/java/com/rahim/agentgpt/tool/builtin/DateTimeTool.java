package com.rahim.agentgpt.tool.builtin;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DateTimeTool implements AgentTool {

    private static final String NAME = "datetime_tool";
    private static final String DESCRIPTION =
            "Get current date/time, convert between time zones, or add/subtract days from a date.";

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
        opProp.put("enum", List.of("NOW", "CONVERT", "ADD_DAYS"));
        opProp.put("description", "Operation to perform.");

        Map<String, Object> tzProp = new LinkedHashMap<>();
        tzProp.put("type", "string");
        tzProp.put("description", "Target IANA timezone ID, e.g. 'UTC', 'Asia/Dhaka', 'America/New_York'.");

        Map<String, Object> dateTimeProp = new LinkedHashMap<>();
        dateTimeProp.put("type", "string");
        dateTimeProp.put("description", "ISO-8601 date-time (for CONVERT) or date YYYY-MM-DD (for ADD_DAYS).");

        Map<String, Object> daysProp = new LinkedHashMap<>();
        daysProp.put("type", "integer");
        daysProp.put("description", "Number of days to add (can be negative) for ADD_DAYS.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("timezone", tzProp);
        properties.put("dateTime", dateTimeProp);
        properties.put("days", daysProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("operation"));
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        String operation = extractOptionalString(input, "operation");
        String op = (operation == null || operation.isBlank()) ? "NOW" : operation.trim().toUpperCase(Locale.ROOT);

        return switch (op) {
            case "NOW" -> handleNow(input);
            case "CONVERT" -> handleConvert(input);
            case "ADD_DAYS" -> handleAddDays(input);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + op + ". Allowed operations: NOW, CONVERT, ADD_DAYS"
            );
        };
    }

    private Map<String, Object> handleNow(Map<String, Object> input) {
        ZoneId zone = parseZone(extractOptionalString(input, "timezone"));
        ZonedDateTime now = ZonedDateTime.now(zone);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "NOW");
        result.put("timezone", zone.getId());
        result.put("date", now.toLocalDate().toString());
        result.put("time", now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        result.put("isoDateTime", now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        result.put("dayOfWeek", now.getDayOfWeek().toString());
        return result;
    }

    private Map<String, Object> handleConvert(Map<String, Object> input) {
        String rawDateTime = extractOptionalString(input, "dateTime");
        if (rawDateTime == null || rawDateTime.isBlank()) {
            throw new IllegalArgumentException("Input field 'dateTime' is required for CONVERT");
        }
        ZoneId targetZone = parseZone(extractOptionalString(input, "timezone"));
        try {
            ZonedDateTime parsed = ZonedDateTime.parse(rawDateTime.trim());
            ZonedDateTime converted = parsed.withZoneSameInstant(targetZone);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("operation", "CONVERT");
            result.put("sourceDateTime", parsed.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            result.put("targetTimezone", targetZone.getId());
            result.put("convertedDateTime", converted.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            return result;
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid ISO-8601 dateTime: " + rawDateTime);
        }
    }

    private Map<String, Object> handleAddDays(Map<String, Object> input) {
        String rawDate = extractOptionalString(input, "dateTime");
        LocalDate baseDate;
        if (rawDate == null || rawDate.isBlank()) {
            baseDate = LocalDate.now(parseZone(extractOptionalString(input, "timezone")));
        } else {
            try {
                baseDate = LocalDate.parse(rawDate.trim());
            } catch (DateTimeException ex) {
                throw new IllegalArgumentException("Invalid date '" + rawDate + "'. Expected YYYY-MM-DD");
            }
        }
        Object rawDays = input.get("days");
        long days;
        if (rawDays instanceof Number number) {
            days = number.longValue();
        } else if (rawDays instanceof String str && !str.isBlank()) {
            try {
                days = Long.parseLong(str.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Input field 'days' must be an integer");
            }
        } else {
            throw new IllegalArgumentException("Input field 'days' is required for ADD_DAYS");
        }

        LocalDate target = baseDate.plusDays(days);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "ADD_DAYS");
        result.put("baseDate", baseDate.toString());
        result.put("daysAdded", days);
        result.put("resultDate", target.toString());
        result.put("dayOfWeek", target.getDayOfWeek().toString());
        return result;
    }

    private ZoneId parseZone(String rawZone) {
        if (rawZone == null || rawZone.isBlank()) {
            return ZoneId.of("UTC");
        }
        try {
            return ZoneId.of(rawZone.trim());
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid timezone ID: " + rawZone);
        }
    }

    private String extractOptionalString(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String str)) {
            throw new IllegalArgumentException("Input field '" + key + "' must be a string");
        }
        return str;
    }
}
