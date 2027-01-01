package com.rahim.agentgpt.tool.builtin;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Email tool supporting DRAFT and SEND. Sending emails always requires explicit human approval.
 */
@Component
public class EmailTool implements AgentTool {

    private static final String NAME = "email_tool";
    private static final String DESCRIPTION =
            "Draft an email or send an email after explicit human approval.";
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final JavaMailSender mailSender;
    private final String smtpHost;
    private final String fromAddress;

    @Autowired
    public EmailTool(
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${app.mail.from:}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.smtpHost = smtpHost != null ? smtpHost.trim() : "";
        this.fromAddress = fromAddress != null ? fromAddress.trim() : "";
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
        opProp.put("enum", List.of("DRAFT", "SEND"));
        opProp.put("description", "DRAFT prepares an email without sending; SEND sends after user approval.");

        Map<String, Object> toProp = new LinkedHashMap<>();
        toProp.put("type", "string");
        toProp.put("description", "Recipient email address.");

        Map<String, Object> subjectProp = new LinkedHashMap<>();
        subjectProp.put("type", "string");
        subjectProp.put("description", "Email subject line.");

        Map<String, Object> bodyProp = new LinkedHashMap<>();
        bodyProp.put("type", "string");
        bodyProp.put("description", "Plain-text email body.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("operation", opProp);
        properties.put("to", toProp);
        properties.put("subject", subjectProp);
        properties.put("body", bodyProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("operation", "to", "subject", "body"));
        return schema;
    }

    @Override
    public boolean requiresApproval(Map<String, Object> input) {
        Object op = input.get("operation");
        return op instanceof String str && "SEND".equalsIgnoreCase(str.trim());
    }

    @Override
    public String describeApprovalReason(Map<String, Object> input) {
        String to = String.valueOf(input.getOrDefault("to", "recipient"));
        String subject = String.valueOf(input.getOrDefault("subject", "(no subject)"));
        return "Send email to " + to + " with subject \"" + subject + "\".";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        String operation = extractRequired(input, "operation").toUpperCase(Locale.ROOT);
        String to = extractRequired(input, "to");
        String subject = extractRequired(input, "subject");
        String body = extractRequired(input, "body");

        if (!EMAIL_PATTERN.matcher(to).matches()) {
            throw new IllegalArgumentException("Invalid recipient email address: " + to);
        }

        if ("DRAFT".equals(operation)) {
            Map<String, Object> draft = new LinkedHashMap<>();
            draft.put("operation", "DRAFT");
            draft.put("status", "DRAFTED");
            draft.put("to", to);
            draft.put("subject", subject);
            draft.put("body", body);
            return draft;
        }

        if (!"SEND".equals(operation)) {
            throw new IllegalArgumentException("Unsupported operation: " + operation + ". Allowed: DRAFT, SEND");
        }

        if (smtpHost.isEmpty() || mailSender == null) {
            Map<String, Object> unavailable = new LinkedHashMap<>();
            unavailable.put("operation", "SEND");
            unavailable.put("available", false);
            unavailable.put("status", "UNAVAILABLE");
            unavailable.put("error", "Email tool is unavailable because SMTP_HOST is not configured.");
            return unavailable;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        if (!fromAddress.isEmpty()) {
            message.setFrom(fromAddress);
        }
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);

        Map<String, Object> sent = new LinkedHashMap<>();
        sent.put("operation", "SEND");
        sent.put("available", true);
        sent.put("status", "SENT");
        sent.put("to", to);
        sent.put("subject", subject);
        return sent;
    }

    private String extractRequired(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof String str) || str.isBlank()) {
            throw new IllegalArgumentException("Input field '" + key + "' is required and must be a non-empty string");
        }
        return str.trim();
    }
}
