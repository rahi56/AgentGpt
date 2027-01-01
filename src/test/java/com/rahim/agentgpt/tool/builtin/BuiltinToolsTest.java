package com.rahim.agentgpt.tool.builtin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BuiltinToolsTest {

    @Test
    void calculatorSupportsStructuredOperationsAndExpressions() {
        CalculatorTool calc = new CalculatorTool();

        assertEquals(0, new BigDecimal("15").compareTo((BigDecimal) calc.execute(Map.of("operation", "ADD", "a", 10, "b", 5)).get("result")));
        assertEquals(0, new BigDecimal("0.3").compareTo((BigDecimal) calc.execute(Map.of("operation", "ADD", "a", "0.1", "b", "0.2")).get("result")));
        assertEquals(0, new BigDecimal("5").compareTo((BigDecimal) calc.execute(Map.of("operation", "SUBTRACT", "a", 10, "b", 5)).get("result")));
        assertEquals(0, new BigDecimal("50").compareTo((BigDecimal) calc.execute(Map.of("operation", "MULTIPLY", "a", 10, "b", 5)).get("result")));
        assertEquals(0, new BigDecimal("2.5").compareTo((BigDecimal) calc.execute(Map.of("operation", "DIVIDE", "a", 5, "b", 2)).get("result")));
        assertEquals(0, new BigDecimal("200").compareTo((BigDecimal) calc.execute(Map.of("operation", "PERCENTAGE", "a", 25, "b", 800)).get("result")));
        assertEquals(0, new BigDecimal("15").compareTo((BigDecimal) calc.execute(Map.of("expression", "(12 + 8) * 3 / 4")).get("result")));

        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("operation", "DIVIDE", "a", 10, "b", 0)));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("operation", "ADD", "a", "abc", "b", 1)));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("operation", "ADD", "a", 1)));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("operation", "MOD", "a", 10, "b", 3)));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("expression", "10 / 0")));
        assertThrows(IllegalArgumentException.class, () -> calc.execute(Map.of("expression", "Runtime.getRuntime()")));
    }

    @Test
    void dateTimeToolSupportsAllOperationsAndValidatesTimezone() {
        DateTimeTool tool = new DateTimeTool();

        assertEquals("UTC", tool.execute(Map.of("operation", "CURRENT_DATE")).get("timezone"));
        assertEquals("Asia/Dhaka", tool.execute(Map.of("operation", "CURRENT_TIME", "timezone", "Asia/Dhaka")).get("timezone"));
        assertTrue(tool.execute(Map.of("operation", "CURRENT_DATETIME", "timezone", "UTC")).containsKey("isoDateTime"));
        assertEquals("FRIDAY", tool.execute(Map.of("operation", "DAY_OF_WEEK", "date", "2027-01-01")).get("dayOfWeek"));
        assertEquals(
                9L,
                tool.execute(Map.of("operation", "DATE_DIFFERENCE", "date", "2027-01-01", "endDate", "2027-01-10"))
                        .get("daysDifference")
        );
        assertEquals(
                "2027-01-06",
                tool.execute(Map.of("operation", "ADD_DAYS", "date", "2027-01-01", "days", 5)).get("resultDate")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> tool.execute(Map.of("operation", "CURRENT_DATE", "timezone", "Invalid/Zone"))
        );
    }

    @Test
    void weatherToolReturnsCurrentAndForecastUsingOpenMeteo() {
        RestClient.Builder geoBuilder = RestClient.builder().baseUrl("https://geocoding-api.open-meteo.com");
        RestClient.Builder wxBuilder = RestClient.builder().baseUrl("https://api.open-meteo.com");
        MockRestServiceServer geoServer = MockRestServiceServer.bindTo(geoBuilder).build();
        MockRestServiceServer wxServer = MockRestServiceServer.bindTo(wxBuilder).build();

        geoServer.expect(requestTo("https://geocoding-api.open-meteo.com/v1/search?name=Dhaka&count=1&language=en&format=json"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"results":[{"name":"Dhaka","country":"Bangladesh","latitude":23.71,"longitude":90.41}]}
                        """, MediaType.APPLICATION_JSON));

        wxServer.expect(requestTo("https://api.open-meteo.com/v1/forecast?latitude=23.71&longitude=90.41&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=2&timezone=auto"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "current":{"temperature_2m":26.5,"relative_humidity_2m":68,"wind_speed_10m":12.3,"weather_code":1},
                          "daily":{
                            "time":["2027-01-01","2027-01-02"],
                            "temperature_2m_max":[28.0,27.5],
                            "temperature_2m_min":[18.0,17.5],
                            "weather_code":[0,2]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        WeatherTool weatherTool = new WeatherTool(geoBuilder.build(), wxBuilder.build());
        Map<String, Object> result = weatherTool.execute(Map.of(
                "operation", "WEATHER_FORECAST",
                "city", "Dhaka",
                "days", 2
        ));

        assertEquals("Dhaka, Bangladesh", result.get("location"));
        assertEquals(true, result.get("externalData"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> forecast = (List<Map<String, Object>>) result.get("forecast");
        assertEquals(2, forecast.size());
        geoServer.verify();
        wxServer.verify();
    }

    @Test
    void weatherToolHandlesUnknownCityAndApiFailure() {
        RestClient.Builder geoBuilder = RestClient.builder().baseUrl("https://geocoding-api.open-meteo.com");
        RestClient.Builder wxBuilder = RestClient.builder().baseUrl("https://api.open-meteo.com");
        MockRestServiceServer geoServer = MockRestServiceServer.bindTo(geoBuilder).build();

        geoServer.expect(requestTo("https://geocoding-api.open-meteo.com/v1/search?name=NoSuchCity&count=1&language=en&format=json"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        WeatherTool weatherTool = new WeatherTool(geoBuilder.build(), wxBuilder.build());
        assertThrows(IllegalArgumentException.class, () -> weatherTool.execute(Map.of("city", "NoSuchCity")));

        geoServer.reset();
        geoServer.expect(requestTo("https://geocoding-api.open-meteo.com/v1/search?name=London&count=1&language=en&format=json"))
                .andRespond(withServerError());
        assertThrows(IllegalStateException.class, () -> weatherTool.execute(Map.of("city", "London")));
    }

    @Test
    void webSearchHandlesMissingKeySuccessAndFailure() {
        WebSearchTool unconfigured = new WebSearchTool("", "https://api.tavily.com");
        Map<String, Object> missing = unconfigured.execute(Map.of("query", "Spring Boot 3.5"));
        assertEquals(false, missing.get("available"));
        assertTrue(missing.get("error").toString().contains("TAVILY_API_KEY"));

        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.tavily.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.tavily.com/search"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"results":[{"title":"Spring Boot","url":"https://spring.io","content":"Java framework"}]}
                        """, MediaType.APPLICATION_JSON));

        WebSearchTool configured = new WebSearchTool(builder.build(), "test-key");
        Map<String, Object> ok = configured.execute(Map.of("query", "Spring Boot", "maxResults", 1));
        assertEquals(true, ok.get("available"));
        assertEquals(true, ok.get("externalInformation"));
        assertEquals(1, ok.get("count"));
        server.verify();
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
