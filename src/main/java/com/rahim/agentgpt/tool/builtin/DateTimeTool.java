package com.rahim.agentgpt.tool.builtin;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Date and time utility tool using the Java Time API.
 * Defaults to UTC when no timezone is supplied.
 */
@Component
public class DateTimeTool implements AgentTool {

    public static final String DEFAULT_TIMEZONE = "UTC";

    private static final String NAME = "datetime_tool";
    private static final String DESCRIPTION =
            "Get current date, time, date-time, day of week, calculate date differences, or add/subtract days. Defaults to UTC timezone.";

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
        opProp.put("enum", List.of(
                "CURRENT_DATE",
                "CURRENT_TIME",
                "CURRENT_DATETIME",
                "DAY_OF_WEEK",
                "DATE_DIFFERENCE",
                "ADD_DAYS",
                "NOW",
                "CONVERT"
        ));
        opProp.put("description", "Date/time operation to perform.");

        Map<String, Object> tzProp = new LinkedHashMap<>();
        tzProp.put("type", "string");
        tzProp.put("description", "IANA timezone ID, e.g. 'UTC', 'Asia/Dhaka', 'America/New_York'. Defaults to UTC.");

        Map<String, Object> dateProp = new LinkedHashMap<>();
        dateProp.put("type", "string");
        dateProp.put("description", "ISO date (YYYY-MM-DD) for DAY_OF_WEEK, ADD_DAYS, or start date for DATE_DIFFERENCE.");

        Map<String, Object> endDateProp = new LinkedHashMap<>();
        endDateProp.put("type", "string");
        endDateProp.put("description", "Second ISO date (YYYY-MM-DD) for DATE_DIFFERENCE.");

        Map<String, Object> dateTimeProp = new LinkedHashMap<>();
        dateTimeProp.put("type", "string");
        dateTimeProp.put("description", "ISO-8601 date-time (for CONVERT) or date YYYY-MM-DD (alias for date).");

        Map<String, Object> daysProp = new LinkedHashMap<>();
        daysProp.put("type", "integer");
        daysProp.put("description", "Number of days to add (can be negative) for ADD_DAYS.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("timezone", tzProp);
        properties.put("date", dateProp);
        properties.put("endDate", endDateProp);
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
        String op = (operation == null || operation.isBlank())
                ? "CURRENT_DATETIME"
                : operation.trim().toUpperCase(Locale.ROOT);

        return switch (op) {
            case "CURRENT_DATE" -> handleCurrentDate(input);
            case "CURRENT_TIME" -> handleCurrentTime(input);
            case "CURRENT_DATETIME", "NOW" -> handleCurrentDateTime(op, input);
            case "DAY_OF_WEEK" -> handleDayOfWeek(input);
            case "DATE_DIFFERENCE" -> handleDateDifference(input);
            case "ADD_DAYS" -> handleAddDays(input);
            case "CONVERT" -> handleConvert(input);
            default -> throw new IllegalArgumentException(
                    "Unsupported operation: " + op
                            + ". Allowed: CURRENT_DATE, CURRENT_TIME, CURRENT_DATETIME, DAY_OF_WEEK, DATE_DIFFERENCE, ADD_DAYS, NOW, CONVERT"
            );
        };
    }

    private Map<String, Object> handleCurrentDate(Map<String, Object> input) {
        ZoneId zone = parseZone(extractOptionalString(input, "timezone"));
        ZonedDateTime now = ZonedDateTime.now(zone);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "CURRENT_DATE");
        result.put("timezone", zone.getId());
        result.put("date", now.toLocalDate().toString());
        result.put("dayOfWeek", now.getDayOfWeek().toString());
        return result;
    }

    private Map<String, Object> handleCurrentTime(Map<String, Object> input) {
        ZoneId zone = parseZone(extractOptionalString(input, "timezone"));
        ZonedDateTime now = ZonedDateTime.now(zone);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "CURRENT_TIME");
        result.put("timezone", zone.getId());
        result.put("time", now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        return result;
    }

    private Map<String, Object> handleCurrentDateTime(String operationName, Map<String, Object> input) {
        ZoneId zone = parseZone(extractOptionalString(input, "timezone"));
        ZonedDateTime now = ZonedDateTime.now(zone);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", operationName);
        result.put("timezone", zone.getId());
        result.put("date", now.toLocalDate().toString());
        result.put("time", now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        result.put("isoDateTime", now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        result.put("dayOfWeek", now.getDayOfWeek().toString());
        return result;
    }

    private Map<String, Object> handleDayOfWeek(Map<String, Object> input) {
        String rawDate = firstNonBlank(extractOptionalString(input, "date"), extractOptionalString(input, "dateTime"));
        LocalDate date = rawDate != null
                ? parseLocalDate(rawDate, "date")
                : LocalDate.now(parseZone(extractOptionalString(input, "timezone")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "DAY_OF_WEEK");
        result.put("date", date.toString());
        result.put("dayOfWeek", date.getDayOfWeek().toString());
        return result;
    }

    private Map<String, Object> handleDateDifference(Map<String, Object> input) {
        String startRaw = firstNonBlank(extractOptionalString(input, "date"), extractOptionalString(input, "startDate"));
        String endRaw = firstNonBlank(extractOptionalString(input, "endDate"), extractOptionalString(input, "dateTime"));
        if (startRaw == null || endRaw == null) {
            throw new IllegalArgumentException(
                    "Input fields 'date' (or 'startDate') and 'endDate' are required for DATE_DIFFERENCE"
            );
        }
        LocalDate startDate = parseLocalDate(startRaw, "date");
        LocalDate endDate = parseLocalDate(endRaw, "endDate");
        long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "DATE_DIFFERENCE");
        result.put("startDate", startDate.toString());
        result.put("endDate", endDate.toString());
        result.put("daysDifference", daysBetween);
        result.put("absoluteDays", Math.abs(daysBetween));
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
        String rawDate = firstNonBlank(extractOptionalString(input, "date"), extractOptionalString(input, "dateTime"));
        LocalDate baseDate = rawDate != null
                ? parseLocalDate(rawDate, "date")
                : LocalDate.now(parseZone(extractOptionalString(input, "timezone")));

        long days = extractLong(input.get("days"), "days");
        LocalDate target = baseDate.plusDays(days);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", "ADD_DAYS");
        result.put("baseDate", baseDate.toString());
        result.put("daysAdded", days);
        result.put("resultDate", target.toString());
        result.put("dayOfWeek", target.getDayOfWeek().toString());
        return result;
    }

    private LocalDate parseLocalDate(String raw, String fieldName) {
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid " + fieldName + " '" + raw + "'. Expected YYYY-MM-DD");
        }
    }

    private long extractLong(Object raw, String key) {
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw instanceof String str && !str.isBlank()) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Input field '" + key + "' must be an integer");
            }
        }
        throw new IllegalArgumentException("Input field '" + key + "' is required and must be an integer");
    }

    private ZoneId parseZone(String rawZone) {
        if (rawZone == null || rawZone.isBlank()) {
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
        try {
            return ZoneId.of(rawZone.trim());
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid timezone ID: " + rawZone);
        }
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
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
