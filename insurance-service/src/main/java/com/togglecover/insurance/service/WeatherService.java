package com.togglecover.insurance.service;

import com.togglecover.common.exception.ExternalServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WeatherService {

    private final RestTemplate restTemplate;

    @Value("${weather.api.provider:openweather}") // openweather, weatherapi, or mock
    private String weatherProvider;

    @Value("${openweather.api.key:}")
    private String openWeatherApiKey;

    @Value("${openweather.api.url:https://api.openweathermap.org/data/2.5}")
    private String openWeatherApiUrl;

    @Value("${weatherapi.api.key:}")
    private String weatherApiKey;

    @Value("${weatherapi.api.url:https://api.weatherapi.com/v1}")
    private String weatherApiUrl;

    @Value("${weather.cache.ttl.minutes:10}")
    private int cacheTtlMinutes;

    @Value("${weather.mock.enabled:true}")
    private boolean mockEnabled;

    /**
     * Get current weather for a specific location
     */
    @Cacheable(value = "weatherCache", key = "'weather_' + #latitude + '_' + #longitude")
    public Map<String, Object> getCurrentWeather(Double latitude, Double longitude) {
        if (mockEnabled) {
            return getMockWeatherData(latitude, longitude);
        }

        try {
            switch (weatherProvider.toLowerCase()) {
                case "openweather":
                    return getOpenWeatherData(latitude, longitude);
                case "weatherapi":
                    return getWeatherApiData(latitude, longitude);
                default:
                    log.warn("Unknown weather provider: {}, using mock data", weatherProvider);
                    return getMockWeatherData(latitude, longitude);
            }
        } catch (Exception e) {
            log.error("Error fetching weather data from {}: {}", weatherProvider, e.getMessage());
            log.info("Falling back to mock weather data");
            return getMockWeatherData(latitude, longitude);
        }
    }

    /**
     * Get weather forecast for the next few days
     */
    @Cacheable(value = "weatherForecastCache", key = "'forecast_' + #latitude + '_' + #longitude")
    public Map<String, Object> getWeatherForecast(Double latitude, Double longitude, int days) {
        if (mockEnabled) {
            return getMockForecastData(latitude, longitude, days);
        }

        try {
            switch (weatherProvider.toLowerCase()) {
                case "openweather":
                    return getOpenWeatherForecast(latitude, longitude, days);
                case "weatherapi":
                    return getWeatherApiForecast(latitude, longitude, days);
                default:
                    return getMockForecastData(latitude, longitude, days);
            }
        } catch (Exception e) {
            log.error("Error fetching weather forecast: {}", e.getMessage());
            return getMockForecastData(latitude, longitude, days);
        }
    }

    /**
     * Get historical weather data
     */
    public Map<String, Object> getHistoricalWeather(Double latitude, Double longitude, String date) {
        // Implementation would depend on provider capabilities
        Map<String, Object> historicalData = new HashMap<>();
        historicalData.put("temperature", 25.0);
        historicalData.put("condition", "clear");
        historicalData.put("precipitation", 0);
        historicalData.put("date", date);
        return historicalData;
    }

    /**
     * Check for extreme weather conditions
     */
    public boolean hasExtremeWeatherConditions(Double latitude, Double longitude) {
        Map<String, Object> weatherData = getCurrentWeather(latitude, longitude);

        String condition = (String) weatherData.get("condition");
        Double temperature = (Double) weatherData.get("temperature");
        Double windSpeed = (Double) weatherData.get("windSpeed");
        Integer precipitation = (Integer) weatherData.get("precipitation");

        // Check for extreme conditions
        boolean isExtreme = condition.contains("storm") ||
                condition.contains("hurricane") ||
                condition.contains("tornado") ||
                temperature > 40 ||
                temperature < -10 ||
                windSpeed > 30 ||
                precipitation > 100;

        if (isExtreme) {
            log.warn("Extreme weather detected at ({}, {}): Condition={}, Temp={}°C, Wind={}m/s, Precipitation={}mm",
                    latitude, longitude, condition, temperature, windSpeed, precipitation);
        }

        return isExtreme;
    }

    private Map<String, Object> getOpenWeatherData(Double latitude, Double longitude) {
        String url = UriComponentsBuilder.fromHttpUrl(openWeatherApiUrl + "/weather")
                .queryParam("lat", latitude)
                .queryParam("lon", longitude)
                .queryParam("appid", openWeatherApiKey)
                .queryParam("units", "metric")
                .build()
                .toUriString();

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            Map<String, Object> mainData = (Map<String, Object>) responseBody.get("main");
            Map<String, Object> weatherArray = ((java.util.List<Map<String, Object>>) responseBody.get("weather")).get(0);
            Map<String, Object> windData = (Map<String, Object>) responseBody.get("wind");

            Map<String, Object> weatherData = new HashMap<>();
            weatherData.put("temperature", mainData.get("temp"));
            weatherData.put("feelsLike", mainData.get("feels_like"));
            weatherData.put("humidity", mainData.get("humidity"));
            weatherData.put("pressure", mainData.get("pressure"));
            weatherData.put("condition", weatherArray.get("description"));
            weatherData.put("conditionCode", weatherArray.get("main"));
            weatherData.put("windSpeed", windData.get("speed"));
            weatherData.put("windDirection", windData.get("deg"));
            weatherData.put("clouds", ((Map<String, Object>) responseBody.get("clouds")).get("all"));
            weatherData.put("visibility", responseBody.get("visibility"));
            weatherData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
            weatherData.put("provider", "openweather");

            // Calculate precipitation if available
            if (responseBody.containsKey("rain")) {
                Map<String, Object> rainData = (Map<String, Object>) responseBody.get("rain");
                weatherData.put("precipitation", rainData.getOrDefault("1h", 0));
            } else if (responseBody.containsKey("snow")) {
                Map<String, Object> snowData = (Map<String, Object>) responseBody.get("snow");
                weatherData.put("precipitation", snowData.getOrDefault("1h", 0));
            } else {
                weatherData.put("precipitation", 0);
            }

            return weatherData;
        } else {
            throw new ExternalServiceException("Failed to fetch weather data from OpenWeather");
        }
    }

    private Map<String, Object> getWeatherApiData(Double latitude, Double longitude) {
        String url = UriComponentsBuilder.fromHttpUrl(weatherApiUrl + "/current.json")
                .queryParam("key", weatherApiKey)
                .queryParam("q", latitude + "," + longitude)
                .build()
                .toUriString();

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            Map<String, Object> currentData = (Map<String, Object>) responseBody.get("current");

            Map<String, Object> weatherData = new HashMap<>();
            weatherData.put("temperature", currentData.get("temp_c"));
            weatherData.put("feelsLike", currentData.get("feelslike_c"));
            weatherData.put("humidity", currentData.get("humidity"));
            weatherData.put("pressure", currentData.get("pressure_mb"));
            weatherData.put("condition", ((Map<String, Object>) currentData.get("condition")).get("text"));
            weatherData.put("conditionCode", ((Map<String, Object>) currentData.get("condition")).get("code"));
            weatherData.put("windSpeed", currentData.get("wind_kph"));
            weatherData.put("windDirection", currentData.get("wind_degree"));
            weatherData.put("clouds", currentData.get("cloud"));
            weatherData.put("visibility", currentData.get("vis_km"));
            weatherData.put("precipitation", currentData.get("precip_mm"));
            weatherData.put("uvIndex", currentData.get("uv"));
            weatherData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
            weatherData.put("provider", "weatherapi");

            return weatherData;
        } else {
            throw new ExternalServiceException("Failed to fetch weather data from WeatherAPI");
        }
    }

    private Map<String, Object> getOpenWeatherForecast(Double latitude, Double longitude, int days) {
        String url = UriComponentsBuilder.fromHttpUrl(openWeatherApiUrl + "/forecast")
                .queryParam("lat", latitude)
                .queryParam("lon", longitude)
                .queryParam("appid", openWeatherApiKey)
                .queryParam("units", "metric")
                .queryParam("cnt", days * 8) // 3-hour intervals
                .build()
                .toUriString();

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            return processOpenWeatherForecast(response.getBody(), days);
        } else {
            throw new ExternalServiceException("Failed to fetch weather forecast from OpenWeather");
        }
    }

    private Map<String, Object> processOpenWeatherForecast(Map<String, Object> responseBody, int days) {
        Map<String, Object> forecastData = new HashMap<>();
        forecastData.put("days", days);
        forecastData.put("provider", "openweather");
        forecastData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));

        java.util.List<Map<String, Object>> forecastList = (java.util.List<Map<String, Object>>) responseBody.get("list");
        java.util.List<Map<String, Object>> dailyForecasts = new java.util.ArrayList<>();

        for (int i = 0; i < Math.min(days, forecastList.size() / 8); i++) {
            Map<String, Object> dailyData = new HashMap<>();

            // Get data for this day (8 entries per day in 3-hour intervals)
            int startIdx = i * 8;
            java.util.List<Map<String, Object>> dayEntries = forecastList.subList(startIdx, Math.min(startIdx + 8, forecastList.size()));

            // Calculate averages
            double avgTemp = dayEntries.stream()
                    .mapToDouble(entry -> (Double) ((Map<String, Object>) entry.get("main")).get("temp"))
                    .average()
                    .orElse(0.0);

            double maxTemp = dayEntries.stream()
                    .mapToDouble(entry -> (Double) ((Map<String, Object>) entry.get("main")).get("temp_max"))
                    .max()
                    .orElse(0.0);

            double minTemp = dayEntries.stream()
                    .mapToDouble(entry -> (Double) ((Map<String, Object>) entry.get("main")).get("temp_min"))
                    .min()
                    .orElse(0.0);

            // Find most common condition
            String mostCommonCondition = dayEntries.stream()
                    .map(entry -> ((Map<String, Object>) ((List<Map<String, Object>>) entry.get("weather")).get(0)).get("description"))
                    .collect(Collectors.groupingBy(c -> c, Collectors.counting()))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("unknown").toString();

            dailyData.put("day", i + 1);
            dailyData.put("avgTemperature", avgTemp);
            dailyData.put("maxTemperature", maxTemp);
            dailyData.put("minTemperature", minTemp);
            dailyData.put("condition", mostCommonCondition);
            dailyData.put("precipitation", dayEntries.stream()
                    .mapToDouble(entry -> {
                        if (entry.containsKey("rain")) {
                            return (Double) ((Map<String, Object>) entry.get("rain")).getOrDefault("3h", 0.0);
                        }
                        return 0.0;
                    })
                    .sum());

            dailyForecasts.add(dailyData);
        }

        forecastData.put("forecast", dailyForecasts);
        return forecastData;
    }

    private Map<String, Object> getWeatherApiForecast(Double latitude, Double longitude, int days) {
        String url = UriComponentsBuilder.fromHttpUrl(weatherApiUrl + "/forecast.json")
                .queryParam("key", weatherApiKey)
                .queryParam("q", latitude + "," + longitude)
                .queryParam("days", days)
                .build()
                .toUriString();

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            return processWeatherApiForecast(response.getBody());
        } else {
            throw new ExternalServiceException("Failed to fetch weather forecast from WeatherAPI");
        }
    }

    private Map<String, Object> processWeatherApiForecast(Map<String, Object> responseBody) {
        Map<String, Object> forecastData = new HashMap<>();
        Map<String, Object> forecastResponse = (Map<String, Object>) responseBody.get("forecast");
        java.util.List<Map<String, Object>> forecastDays = (java.util.List<Map<String, Object>>) forecastResponse.get("forecastday");

        java.util.List<Map<String, Object>> dailyForecasts = new java.util.ArrayList<>();

        for (Map<String, Object> dayData : forecastDays) {
            Map<String, Object> dayForecast = (Map<String, Object>) dayData.get("day");
            Map<String, Object> astroData = (Map<String, Object>) dayData.get("astro");

            Map<String, Object> dailyData = new HashMap<>();
            dailyData.put("date", dayData.get("date"));
            dailyData.put("avgTemperature", dayForecast.get("avgtemp_c"));
            dailyData.put("maxTemperature", dayForecast.get("maxtemp_c"));
            dailyData.put("minTemperature", dayForecast.get("mintemp_c"));
            dailyData.put("condition", ((Map<String, Object>) dayForecast.get("condition")).get("text"));
            dailyData.put("maxWind", dayForecast.get("maxwind_kph"));
            dailyData.put("precipitation", dayForecast.get("totalprecip_mm"));
            dailyData.put("uvIndex", dayForecast.get("uv"));
            dailyData.put("sunrise", astroData.get("sunrise"));
            dailyData.put("sunset", astroData.get("sunset"));

            dailyForecasts.add(dailyData);
        }

        forecastData.put("forecast", dailyForecasts);
        forecastData.put("provider", "weatherapi");
        forecastData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));

        return forecastData;
    }

    private Map<String, Object> getMockWeatherData(Double latitude, Double longitude) {
        // Generate realistic mock weather data based on location and season
        Map<String, Object> weatherData = new HashMap<>();

        // Simulate temperature based on latitude (cooler near poles, warmer near equator)
        double baseTemp = 25 - (Math.abs(latitude) * 0.5);

        // Add seasonal variation
        int month = LocalDateTime.now().getMonthValue();
        double seasonalAdjustment = Math.sin((month - 3) * Math.PI / 6) * 10; // ±10°C variation
        double temperature = baseTemp + seasonalAdjustment + (Math.random() * 5 - 2.5);

        // Simulate weather conditions
        String[] conditions = {"clear", "partly cloudy", "cloudy", "light rain", "moderate rain", "heavy rain", "storm"};
        String condition = conditions[(int) (Math.random() * conditions.length)];

        // Wind speed (0-15 m/s)
        double windSpeed = Math.random() * 15;

        // Precipitation (0-50 mm)
        int precipitation = condition.contains("rain") || condition.contains("storm")
                ? (int) (Math.random() * 50)
                : 0;

        weatherData.put("temperature", temperature);
        weatherData.put("feelsLike", temperature - (windSpeed > 10 ? 3 : 0));
        weatherData.put("humidity", (int) (Math.random() * 40) + 40); // 40-80%
        weatherData.put("pressure", (int) (Math.random() * 20) + 1000); // 1000-1020 hPa
        weatherData.put("condition", condition);
        weatherData.put("conditionCode", getConditionCode(condition));
        weatherData.put("windSpeed", windSpeed);
        weatherData.put("windDirection", (int) (Math.random() * 360));
        weatherData.put("clouds", condition.contains("cloud") || condition.contains("rain")
                ? (int) (Math.random() * 50) + 50
                : (int) (Math.random() * 30));
        weatherData.put("visibility", condition.contains("fog") || condition.contains("heavy rain")
                ? (int) (Math.random() * 2) + 1
                : (int) (Math.random() * 8) + 2);
        weatherData.put("precipitation", precipitation);
        weatherData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
        weatherData.put("provider", "mock");
        weatherData.put("isMock", true);

        return weatherData;
    }

    private Map<String, Object> getMockForecastData(Double latitude, Double longitude, int days) {
        Map<String, Object> forecastData = new HashMap<>();
        forecastData.put("days", days);
        forecastData.put("provider", "mock");
        forecastData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
        forecastData.put("isMock", true);

        java.util.List<Map<String, Object>> dailyForecasts = new java.util.ArrayList<>();
        double baseTemp = 25 - (Math.abs(latitude) * 0.5);

        for (int i = 0; i < days; i++) {
            Map<String, Object> dailyData = new HashMap<>();

            // Temperature trend (random walk)
            double tempTrend = baseTemp + (Math.random() * 10 - 5) + (Math.sin(i * 0.5) * 3);

            String[] conditions = {"clear", "partly cloudy", "cloudy", "light rain", "moderate rain"};
            String condition = conditions[(int) (Math.random() * conditions.length)];

            dailyData.put("day", i + 1);
            dailyData.put("avgTemperature", tempTrend);
            dailyData.put("maxTemperature", tempTrend + (Math.random() * 3) + 2);
            dailyData.put("minTemperature", tempTrend - (Math.random() * 3) - 2);
            dailyData.put("condition", condition);
            dailyData.put("precipitation", condition.contains("rain") ? (int) (Math.random() * 30) : 0);

            dailyForecasts.add(dailyData);
        }

        forecastData.put("forecast", dailyForecasts);
        return forecastData;
    }

    private String getConditionCode(String condition) {
        return switch (condition.toLowerCase()) {
            case "clear" -> "01d";
            case "partly cloudy" -> "02d";
            case "cloudy" -> "03d";
            case "light rain" -> "10d";
            case "moderate rain", "heavy rain" -> "09d";
            case "storm" -> "11d";
            default -> "50d";
        };
    }
}