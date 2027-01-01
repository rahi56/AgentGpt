package com.rahim.agentgpt.tool.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.rahim.agentgpt.tool.model.AgentTool;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Retrieves real current weather and short-term forecast using Open-Meteo APIs (no API key required).
 */
@Component
public class WeatherTool implements AgentTool {

    private static final String NAME = "weather_tool";
    private static final String DESCRIPTION =
            "Get current weather and forecast for a city using Open-Meteo (temperature, humidity, wind speed, condition).";

    private final RestClient geocodingClient;
    private final RestClient forecastClient;

    @Autowired
    public WeatherTool() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.geocodingClient = RestClient.builder()
                .baseUrl("https://geocoding-api.open-meteo.com")
                .requestFactory(factory)
                .build();
        this.forecastClient = RestClient.builder()
                .baseUrl("https://api.open-meteo.com")
                .requestFactory(factory)
                .build();
    }

    public WeatherTool(RestClient geocodingClient, RestClient forecastClient) {
        this.geocodingClient = geocodingClient;
        this.forecastClient = forecastClient;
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
        Map<String, Object> cityProp = new LinkedHashMap<>();
        cityProp.put("type", "string");
        cityProp.put("description", "City name to look up weather for, e.g. London or Dhaka.");

        Map<String, Object> daysProp = new LinkedHashMap<>();
        daysProp.put("type", "integer");
        daysProp.put("description", "Number of forecast days (1 to 7, default 3).");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("city", cityProp);
        properties.put("days", daysProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("city"));
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        Object rawCity = input.get("city");
        if (!(rawCity instanceof String city) || city.isBlank()) {
            throw new IllegalArgumentException("Input field 'city' is required and must be a non-empty string");
        }
        int days = extractDays(input.get("days"));
        String encodedCity = URLEncoder.encode(city.trim(), StandardCharsets.UTF_8);

        JsonNode geoResponse = geocodingClient.get()
                .uri("/v1/search?name=" + encodedCity + "&count=1&language=en&format=json")
                .retrieve()
                .body(JsonNode.class);

        if (geoResponse == null || !geoResponse.has("results") || geoResponse.get("results").isEmpty()) {
            throw new IllegalArgumentException("Location not found for city: " + city.trim());
        }

        JsonNode location = geoResponse.get("results").get(0);
        double latitude = location.path("latitude").asDouble();
        double longitude = location.path("longitude").asDouble();
        String resolvedName = location.path("name").asText(city.trim());
        String country = location.path("country").asText("");

        JsonNode weatherResponse = forecastClient.get()
                .uri("/v1/forecast?latitude=" + latitude
                        + "&longitude=" + longitude
                        + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
                        + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                        + "&forecast_days=" + days
                        + "&timezone=auto")
                .retrieve()
                .body(JsonNode.class);

        if (weatherResponse == null || !weatherResponse.has("current")) {
            throw new IllegalStateException("Weather service returned an empty response");
        }

        JsonNode current = weatherResponse.get("current");
        Map<String, Object> currentMap = new LinkedHashMap<>();
        currentMap.put("temperatureC", current.path("temperature_2m").asDouble());
        currentMap.put("humidityPercent", current.path("relative_humidity_2m").asInt());
        currentMap.put("windSpeedKmh", current.path("wind_speed_10m").asDouble());
        int currentCode = current.path("weather_code").asInt(-1);
        currentMap.put("condition", describeWeatherCode(currentCode));

        List<Map<String, Object>> forecastList = new ArrayList<>();
        JsonNode daily = weatherResponse.path("daily");
        JsonNode dates = daily.path("time");
        JsonNode maxTemps = daily.path("temperature_2m_max");
        JsonNode minTemps = daily.path("temperature_2m_min");
        JsonNode codes = daily.path("weather_code");

        for (int i = 0; i < dates.size(); i++) {
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", dates.get(i).asText());
            day.put("maxTempC", maxTemps.path(i).asDouble());
            day.put("minTempC", minTemps.path(i).asDouble());
            day.put("condition", describeWeatherCode(codes.path(i).asInt(-1)));
            forecastList.add(day);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("location", country.isBlank() ? resolvedName : resolvedName + ", " + country);
        result.put("latitude", latitude);
        result.put("longitude", longitude);
        result.put("current", currentMap);
        result.put("forecast", forecastList);
        result.put("source", "Open-Meteo");
        return result;
    }

    private int extractDays(Object rawDays) {
        if (rawDays == null) {
            return 3;
        }
        int days;
        if (rawDays instanceof Number num) {
            days = num.intValue();
        } else if (rawDays instanceof String str && !str.isBlank()) {
            try {
                days = Integer.parseInt(str.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Input field 'days' must be an integer between 1 and 7");
            }
        } else {
            throw new IllegalArgumentException("Input field 'days' must be an integer between 1 and 7");
        }
        if (days < 1 || days > 7) {
            throw new IllegalArgumentException("Input field 'days' must be between 1 and 7");
        }
        return days;
    }

    private String describeWeatherCode(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1, 2, 3 -> "Partly cloudy";
            case 45, 48 -> "Fog";
            case 51, 53, 55 -> "Drizzle";
            case 61, 63, 65 -> "Rain";
            case 66, 67 -> "Freezing rain";
            case 71, 73, 75, 77 -> "Snow";
            case 80, 81, 82 -> "Rain showers";
            case 85, 86 -> "Snow showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm with hail";
            default -> "Unknown";
        };
    }
}
