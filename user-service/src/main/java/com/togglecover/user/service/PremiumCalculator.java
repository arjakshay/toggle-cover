package com.togglecover.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PremiumCalculator {

    private final WeatherService weatherService;
    private final HealthScoreService healthScoreService;

    public double calculatePremium(String userId, Double latitude, Double longitude) {
        double basePremium = 10.0; // Base premium

        // Weather factor
        double weatherFactor = calculateWeatherFactor(latitude, longitude);

        // Time factor
        double timeFactor = calculateTimeFactor();

        // Day factor
        double dayFactor = calculateDayFactor(LocalDate.now());

        // Health score factor
        double healthFactor = calculateHealthFactor(userId);

        // Location risk factor
        double locationFactor = calculateLocationFactor(latitude, longitude);

        // Calculate final premium
        double premium = basePremium * weatherFactor * timeFactor * dayFactor * healthFactor * locationFactor;

        // Round to 2 decimal places
        premium = Math.round(premium * 100.0) / 100.0;

        log.debug("Premium calculated for user {}: {} (factors: weather={}, time={}, day={}, health={}, location={})",
                userId, premium, weatherFactor, timeFactor, dayFactor, healthFactor, locationFactor);

        return premium;
    }

    private double calculateWeatherFactor(Double latitude, Double longitude) {
        try {
            String weatherCondition = weatherService.getWeatherCondition(latitude, longitude);

            switch (weatherCondition.toLowerCase()) {
                case "rain":
                case "drizzle":
                    return 1.3;
                case "storm":
                case "thunderstorm":
                    return 1.5;
                case "extreme heat":
                case "extreme cold":
                    return 1.2;
                case "fog":
                case "mist":
                    return 1.1;
                default:
                    return 1.0;
            }
        } catch (Exception e) {
            log.error("Error calculating weather factor: {}", e.getMessage());
            return 1.0;
        }
    }

    private double calculateTimeFactor() {
        int hour = LocalDateTime.now().getHour();

        if (hour >= 22 || hour < 6) { // Night (10 PM - 6 AM)
            return 1.3;
        } else if (hour >= 18 && hour < 22) { // Evening (6 PM - 10 PM)
            return 1.15;
        } else if ((hour >= 7 && hour < 10) || (hour >= 17 && hour < 19)) { // Rush hours
            return 1.1;
        } else {
            return 1.0;
        }
    }

    private double calculateDayFactor(LocalDate date) {
        String dayOfWeek = date.getDayOfWeek().toString();

        switch (dayOfWeek) {
            case "SATURDAY":
            case "SUNDAY":
                return 1.2;
            case "FRIDAY":
                return 1.1;
            default:
                return 1.0;
        }
    }

    private double calculateHealthFactor(String userId) {
        try {
            int healthScore = healthScoreService.getHealthScore(userId);

            if (healthScore >= 80) {
                return 0.9; // 10% discount for excellent health
            } else if (healthScore >= 60) {
                return 1.0; // Normal premium for good health
            } else if (healthScore >= 40) {
                return 1.1; // 10% extra for average health
            } else {
                return 1.3; // 30% extra for poor health
            }
        } catch (Exception e) {
            log.error("Error calculating health factor: {}", e.getMessage());
            return 1.0;
        }
    }

    private double calculateLocationFactor(Double latitude, Double longitude) {
        try {
            // In production, this would call a location risk API
            // For now, using a simple implementation

            // Check if it's a high-risk area (industrial zones, high crime areas, etc.)
            boolean isHighRiskArea = isHighRiskArea(latitude, longitude);
            boolean isMediumRiskArea = isMediumRiskArea(latitude, longitude);

            if (isHighRiskArea) {
                return 1.25;
            } else if (isMediumRiskArea) {
                return 1.1;
            } else {
                return 1.0;
            }
        } catch (Exception e) {
            log.error("Error calculating location factor: {}", e.getMessage());
            return 1.0;
        }
    }

    private boolean isHighRiskArea(Double latitude, Double longitude) {
        // Simplified implementation
        // In production, integrate with GIS data or external APIs
        return false;
    }

    private boolean isMediumRiskArea(Double latitude, Double longitude) {
        // Simplified implementation
        // In production, integrate with GIS data or external APIs
        return false;
    }
}