package com.togglecover.user.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class WeatherService {

    public String getWeatherCondition(Double latitude, Double longitude) {
        // In production, this would call an external weather API
        // For now, return a mock condition

        log.debug("Getting weather condition for coordinates: {}, {}", latitude, longitude);

        // Mock implementation - in real app, integrate with OpenWeatherMap or similar
        String[] conditions = {"Clear", "Cloudy", "Rain", "Storm", "Fog", "Extreme Heat"};
        int randomIndex = (int) (Math.random() * conditions.length);

        return conditions[randomIndex];
    }

    public Double getTemperature(Double latitude, Double longitude) {
        // Mock implementation
        return 25.0 + (Math.random() * 15); // Between 25-40°C
    }

    public Integer getAirQualityIndex(Double latitude, Double longitude) {
        // Mock implementation
        return 50 + (int) (Math.random() * 100); // Between 50-150
    }
}