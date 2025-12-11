package com.togglecover.insurance.service;

import com.togglecover.insurance.model.RiskFactor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PremiumCalculator {

    private final RestTemplate restTemplate;
    private final WeatherService weatherService;
    private final AirQualityService airQualityService;

    @Value("${openweather.api-key}")
    private String weatherApiKey;

//    @Value("${aqicn.api-key}")
//    private String airQualityApiKey;
//
//    @Value("${aqicn.api-url:https://api.waqi.info}")
//    private String aqicnUrl; // ADD THIS LINE

    private static final BigDecimal BASE_PREMIUM = BigDecimal.valueOf(10);
    private static final BigDecimal BASE_SUM_INSURED = BigDecimal.valueOf(100000);

    public BigDecimal calculateBasePremium(BigDecimal sumInsured) {
        // Premium is 0.01% of sum insured
        return sumInsured.multiply(BigDecimal.valueOf(0.0001))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateDynamicPremium(String userId, Double latitude, Double longitude,
                                              Integer healthScore, LocalDate date) {

        BigDecimal premium = BASE_PREMIUM;

        // 1. Weather factor
        RiskFactor weatherFactor = calculateWeatherFactor(latitude, longitude);
        premium = premium.multiply(weatherFactor.getMultiplier());

        // 2. Location risk factor
        RiskFactor locationFactor = calculateLocationRiskFactor(latitude, longitude);
        premium = premium.multiply(locationFactor.getMultiplier());

        // 3. Health score factor
        RiskFactor healthFactor = calculateHealthFactor(healthScore);
        premium = premium.multiply(healthFactor.getMultiplier());

        // 4. Day of week factor (weekends are riskier)
        RiskFactor dayFactor = calculateDayFactor(date);
        premium = premium.multiply(dayFactor.getMultiplier());

        // 5. Time of day factor (night is riskier)
        RiskFactor timeFactor = calculateTimeFactor();
        premium = premium.multiply(timeFactor.getMultiplier());

        return premium.setScale(2, RoundingMode.HALF_UP);
    }

    private RiskFactor calculateWeatherFactor(Double latitude, Double longitude) {
        try {
            Map<String, Object> weatherData = weatherService.getCurrentWeather(latitude, longitude);

            String condition = (String) weatherData.get("condition");
            Double temperature = (Double) weatherData.get("temperature");
            Double windSpeed = (Double) weatherData.get("windSpeed");
            Integer precipitation = (Integer) weatherData.get("precipitation");

            BigDecimal multiplier = BigDecimal.ONE;
            String reason = "Normal weather";

            if (condition.contains("rain") || condition.contains("storm")) {
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.3));
                reason = "Rainy/stormy weather";
            }

            if (temperature > 35 || temperature < 10) {
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.2));
                reason = "Extreme temperature";
            }

            if (windSpeed > 20) {
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.15));
                reason = "High wind speed";
            }

            if (precipitation > 50) {
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.25));
                reason = "Heavy precipitation";
            }

            return RiskFactor.builder()
                    .multiplier(multiplier)
                    .reason(reason)
                    .data(weatherData)
                    .build();

        } catch (Exception e) {
            log.error("Error fetching weather data: {}", e.getMessage());
            return RiskFactor.builder()
                    .multiplier(BigDecimal.ONE)
                    .reason("Weather data unavailable")
                    .build();
        }
    }

    private RiskFactor calculateLocationRiskFactor(Double latitude, Double longitude) {
        try {
            // Get air quality index
            Map<String, Object> aqiData = airQualityService.getAirQualityIndex(latitude, longitude);
            Integer aqi = (Integer) aqiData.get("aqi");

            // Get AQI multiplier for premium calculation
            BigDecimal aqiMultiplier = airQualityService.getAQIMultiplier(latitude, longitude);

            // Get traffic density (simplified)
            Integer trafficDensity = getTrafficDensity(latitude, longitude);

            // Get crime rate data
            Integer crimeIndex = getCrimeIndex(latitude, longitude);

            BigDecimal multiplier = BigDecimal.ONE;
            StringBuilder reason = new StringBuilder("Normal location risk");

            // Apply AQI multiplier
            multiplier = multiplier.multiply(aqiMultiplier);
            if (aqiMultiplier.compareTo(BigDecimal.ONE) > 0) {
                reason.append(", Poor air quality (AQI: ").append(aqi).append(")");
            }

            if (trafficDensity > 7) { // High traffic
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.15));
                reason.append(", High traffic density");
            }

            if (crimeIndex > 5) { // High crime area
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.25));
                reason.append(", High crime area");
            }

            // Check if industrial area
            if (isIndustrialArea(latitude, longitude)) {
                multiplier = multiplier.multiply(BigDecimal.valueOf(1.1));
                reason.append(", Industrial area");
            }

            Map<String, Object> data = new HashMap<>();
            data.put("aqi", aqi);
            data.put("aqiLevel", aqiData.get("aqiLevel"));
            data.put("trafficDensity", trafficDensity);
            data.put("crimeIndex", crimeIndex);

            return RiskFactor.builder()
                    .multiplier(multiplier)
                    .reason(reason.toString())
                    .data(data)
                    .build();

        } catch (Exception e) {
            log.error("Error calculating location risk: {}", e.getMessage());
            return RiskFactor.builder()
                    .multiplier(BigDecimal.ONE)
                    .reason("Location data unavailable")
                    .build();
        }
    }

    private RiskFactor calculateHealthFactor(Integer healthScore) {
        BigDecimal multiplier;
        String reason;

        if (healthScore >= 80) {
            multiplier = BigDecimal.valueOf(0.9);
            reason = "Excellent health score";
        } else if (healthScore >= 60) {
            multiplier = BigDecimal.valueOf(1.0);
            reason = "Good health score";
        } else if (healthScore >= 40) {
            multiplier = BigDecimal.valueOf(1.1);
            reason = "Average health score";
        } else {
            multiplier = BigDecimal.valueOf(1.3);
            reason = "Low health score";
        }

        Map<String, Object> data = new HashMap<>();
        data.put("healthScore", healthScore);

        return RiskFactor.builder()
                .multiplier(multiplier)
                .reason(reason)
                .data(data)
                .build();
    }

    private RiskFactor calculateDayFactor(LocalDate date) {
        String dayOfWeek = date.getDayOfWeek().toString();

        BigDecimal multiplier;
        String reason;

        switch (dayOfWeek) {
            case "SATURDAY":
            case "SUNDAY":
                multiplier = BigDecimal.valueOf(1.2);
                reason = "Weekend - higher risk";
                break;
            case "FRIDAY":
                multiplier = BigDecimal.valueOf(1.1);
                reason = "Friday - moderate risk";
                break;
            default:
                multiplier = BigDecimal.ONE;
                reason = "Weekday - normal risk";
        }

        Map<String, Object> data = new HashMap<>();
        data.put("dayOfWeek", dayOfWeek);

        return RiskFactor.builder()
                .multiplier(multiplier)
                .reason(reason)
                .data(data)
                .build();
    }

    private RiskFactor calculateTimeFactor() {
        int hour = java.time.LocalTime.now().getHour();

        BigDecimal multiplier;
        String reason;

        if (hour >= 22 || hour < 6) { // Night
            multiplier = BigDecimal.valueOf(1.3);
            reason = "Night time - higher risk";
        } else if (hour >= 18 && hour < 22) { // Evening
            multiplier = BigDecimal.valueOf(1.15);
            reason = "Evening - moderate risk";
        } else if (hour >= 7 && hour < 10) { // Morning rush hour
            multiplier = BigDecimal.valueOf(1.1);
            reason = "Morning rush hour";
        } else if (hour >= 17 && hour < 19) { // Evening rush hour
            multiplier = BigDecimal.valueOf(1.1);
            reason = "Evening rush hour";
        } else {
            multiplier = BigDecimal.ONE;
            reason = "Normal time - standard risk";
        }

        Map<String, Object> data = new HashMap<>();
        data.put("hour", hour);

        return RiskFactor.builder()
                .multiplier(multiplier)
                .reason(reason)
                .data(data)
                .build();
    }

    private Integer getAirQualityIndex(Double latitude, Double longitude) {
        try {
            Map<String, Object> aqiData = airQualityService.getAirQualityIndex(latitude, longitude);
            return (Integer) aqiData.get("aqi");
        } catch (Exception e) {
            log.error("Error fetching AQI: {}", e.getMessage());
            return 50; // Default average AQI
        }
    }

    private Integer getTrafficDensity(Double latitude, Double longitude) {
        // Simplified implementation
        // In production, integrate with Google Maps Traffic API
        return (int) (Math.random() * 10); // 0-10 scale
    }

    private Integer getCrimeIndex(Double latitude, Double longitude) {
        // Simplified implementation
        // In production, integrate with police crime data API
        return (int) (Math.random() * 10); // 0-10 scale
    }

    private boolean isIndustrialArea(Double latitude, Double longitude) {
        // Simplified implementation
        // In production, use GIS data or land use maps
        return Math.random() > 0.7; // 30% chance
    }
}