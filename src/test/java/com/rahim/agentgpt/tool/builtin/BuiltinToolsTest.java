package com.rahim.agentgpt.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class BuiltinToolsTest {

    @Test
    void calculatorEvaluatesSafeExpressionsAndRejectsInvalidOnes() {
        CalculatorTool calc = new CalculatorTool();

        assertEquals(15L, calc.execute(Map.of("expression", "(12 + 8) * 3 / 4")).get("result"));
        assertEquals(2.5, calc.execute(Map.of("expression", "5 / 2")).get("result"));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("expression", "10 / 0")));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("expression", "Runtime.getRuntime()")));
    }

    @Test
    void dateTimeToolHandlesNowConvertAndAddDays() {
        DateTimeTool tool = new DateTimeTool();

        Map<String, Object> now = tool.execute(Map.of("operation", "NOW", "timezone", "UTC"));
        assertEquals("UTC", now.get("timezone"));

        Map<String, Object> added = tool.execute(Map.of(
                "operation", "ADD_DAYS",
                "dateTime", "2027-01-01",
                "days", 5
        ));
        assertEquals("2027-01-06", added.get("resultDate"));
    }

    @Test
    void webSearchReportsUnavailableWhenApiKeyMissing() {
        WebSearchTool searchTool = new WebSearchTool("", "https://api.tavily.com");
        Map<String, Object> result = searchTool.execute(Map.of("query", "Spring Boot 3.5"));

        assertEquals(false, result.get("available"));
        assertTrue(result.get("error").toString().contains("TAVILY_API_KEY"));
    }

    @Test
    void emailToolRequiresApprovalOnlyForSendAndDraftsCleanly() {
        EmailTool emailTool = new EmailTool(null, "", "");

        assertFalse(emailTool.requiresApproval(Map.of("operation", "DRAFT")));
        assertTrue(emailTool.requiresApproval(Map.of("operation", "SEND")));

        Map<String, Object> draft = emailTool.execute(Map.of(
                "operation", "DRAFT",
                "to", "test@example.com",
                "subject", "Hello",
                "body", "Test message"
        ));
        assertEquals("DRAFTED", draft.get("status"));

        Map<String, Object> sendWithoutSmtp = emailTool.execute(Map.of(
                "operation", "SEND",
                "to", "test@example.com",
                "subject", "Hello",
                "body", "Test message"
        ));
        assertEquals("UNAVAILABLE", sendWithoutSmtp.get("status"));
    }
}
