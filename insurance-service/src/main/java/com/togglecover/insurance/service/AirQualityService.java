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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AirQualityService {

    private final RestTemplate restTemplate;

    @Value("${aqicn.api.url:https://api.waqi.info}")
    private String aqicnUrl;

    @Value("${aqicn.api.key:}")
    private String aqicnApiKey;

    @Value("${airvisual.api.url:https://api.airvisual.com/v2}")
    private String airVisualUrl;

    @Value("${airvisual.api.key:}")
    private String airVisualApiKey;

    @Value("${aqi.mock.enabled:true}")
    private boolean mockEnabled;

    @Value("${aqi.cache.ttl.minutes:30}")
    private int cacheTtlMinutes;

    /**
     * Get current air quality index for a location
     */
    @Cacheable(value = "aqiCache", key = "'aqi_' + #latitude + '_' + #longitude")
    public Map<String, Object> getAirQualityIndex(Double latitude, Double longitude) {
        if (mockEnabled) {
            return getMockAQIData(latitude, longitude);
        }

        try {
            // Try AQICN first
            return getAQICNData(latitude, longitude);
        } catch (Exception e) {
            log.warn("Failed to get AQI from AQICN: {}", e.getMessage());

            try {
                // Fallback to AirVisual
                return getAirVisualData(latitude, longitude);
            } catch (Exception ex) {
                log.error("Failed to get AQI from all providers: {}", ex.getMessage());
                log.info("Using mock AQI data");
                return getMockAQIData(latitude, longitude);
            }
        }
    }

    /**
     * Get AQI from AQICN service
     */
    private Map<String, Object> getAQICNData(Double latitude, Double longitude) {
        String url = UriComponentsBuilder.fromHttpUrl(aqicnUrl + "/feed/geo:" + latitude + ";" + longitude + "/")
                .queryParam("token", aqicnApiKey)
                .build()
                .toUriString();

        log.debug("Fetching AQI from AQICN: {}", url);

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();

            if ("ok".equals(responseBody.get("status"))) {
                Map<String, Object> data = (Map<String, Object>) responseBody.get("data");
                Integer aqi = (Integer) data.get("aqi");
                Map<String, Object> iaqi = (Map<String, Object>) data.get("iaqi");
                Map<String, Object> city = (Map<String, Object>) data.get("city");

                Map<String, Object> aqiData = new HashMap<>();
                aqiData.put("aqi", aqi);
                aqiData.put("aqiLevel", getAQILevel(aqi));
                aqiData.put("pm25", getPollutantValue(iaqi, "pm25"));
                aqiData.put("pm10", getPollutantValue(iaqi, "pm10"));
                aqiData.put("o3", getPollutantValue(iaqi, "o3"));
                aqiData.put("no2", getPollutantValue(iaqi, "no2"));
                aqiData.put("so2", getPollutantValue(iaqi, "so2"));
                aqiData.put("co", getPollutantValue(iaqi, "co"));
                aqiData.put("city", city.get("name"));
                aqiData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
                aqiData.put("provider", "aqicn");

                log.info("AQI for location ({}, {}): {} - {}",
                        latitude, longitude, aqi, getAQILevel(aqi));

                return aqiData;
            } else {
                throw new ExternalServiceException("AQICN API returned error status");
            }
        } else {
            throw new ExternalServiceException("Failed to fetch AQI from AQICN");
        }
    }

    /**
     * Get AQI from AirVisual service (fallback)
     */
    private Map<String, Object> getAirVisualData(Double latitude, Double longitude) {
        String url = UriComponentsBuilder.fromHttpUrl(airVisualUrl + "/nearest_city")
                .queryParam("lat", latitude)
                .queryParam("lon", longitude)
                .queryParam("key", airVisualApiKey)
                .build()
                .toUriString();

        log.debug("Fetching AQI from AirVisual: {}", url);

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();

            if ("success".equals(responseBody.get("status"))) {
                Map<String, Object> data = (Map<String, Object>) responseBody.get("data");
                Map<String, Object> current = (Map<String, Object>) data.get("current");
                Map<String, Object> pollution = (Map<String, Object>) current.get("pollution");

                Integer aqi = (Integer) pollution.get("aqius");
                Map<String, Object> city = (Map<String, Object>) data.get("city");

                Map<String, Object> aqiData = new HashMap<>();
                aqiData.put("aqi", aqi);
                aqiData.put("aqiLevel", getAQILevel(aqi));
                aqiData.put("pm25", pollution.get("aqius")); // AirVisual uses AQI US
                aqiData.put("city", city.get("city"));
                aqiData.put("state", city.get("state"));
                aqiData.put("country", city.get("country"));
                aqiData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
                aqiData.put("provider", "airvisual");

                log.info("AQI from AirVisual for location ({}, {}): {} - {}",
                        latitude, longitude, aqi, getAQILevel(aqi));

                return aqiData;
            } else {
                throw new ExternalServiceException("AirVisual API returned error status");
            }
        } else {
            throw new ExternalServiceException("Failed to fetch AQI from AirVisual");
        }
    }

    /**
     * Get mock AQI data for local development
     */
    private Map<String, Object> getMockAQIData(Double latitude, Double longitude) {
        // Simulate AQI based on location patterns
        // Urban areas tend to have worse AQI
        boolean isUrban = Math.abs(latitude - 19.0760) < 5 ||  // Near Mumbai
                Math.abs(latitude - 28.7041) < 5 ||  // Near Delhi
                Math.abs(latitude - 13.0827) < 5;   // Near Chennai

        // Industrial areas have worse AQI
        boolean isIndustrial = Math.random() > 0.7;

        // Time of day effect (worse during rush hours)
        int hour = LocalDateTime.now().getHour();
        boolean isRushHour = (hour >= 7 && hour < 10) || (hour >= 17 && hour < 20);

        // Calculate base AQI
        int baseAqi = isUrban ? 80 : 50;
        if (isIndustrial) baseAqi += 30;
        if (isRushHour) baseAqi += 20;

        // Add some randomness
        int aqi = baseAqi + (int)(Math.random() * 40) - 20;
        aqi = Math.max(0, Math.min(500, aqi)); // Keep within 0-500 range

        Map<String, Object> aqiData = new HashMap<>();
        aqiData.put("aqi", aqi);
        aqiData.put("aqiLevel", getAQILevel(aqi));
        aqiData.put("pm25", aqi + (int)(Math.random() * 20) - 10);
        aqiData.put("pm10", aqi + (int)(Math.random() * 30) - 15);
        aqiData.put("o3", (int)(Math.random() * 100));
        aqiData.put("no2", (int)(Math.random() * 80));
        aqiData.put("so2", (int)(Math.random() * 60));
        aqiData.put("co", Math.random() * 5);
        aqiData.put("city", isUrban ? "Urban Area" : "Suburban Area");
        aqiData.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
        aqiData.put("provider", "mock");
        aqiData.put("isMock", true);

        log.debug("Mock AQI for location ({}, {}): {} - {}",
                latitude, longitude, aqi, getAQILevel(aqi));

        return aqiData;
    }

    /**
     * Get AQI level description based on AQI value
     */
    private String getAQILevel(Integer aqi) {
        if (aqi == null) return "Unknown";

        if (aqi <= 50) return "Good";
        if (aqi <= 100) return "Moderate";
        if (aqi <= 150) return "Unhealthy for Sensitive Groups";
        if (aqi <= 200) return "Unhealthy";
        if (aqi <= 300) return "Very Unhealthy";
        return "Hazardous";
    }

    /**
     * Get pollutant value from IAQI map
     */
    private Double getPollutantValue(Map<String, Object> iaqi, String pollutant) {
        if (iaqi != null && iaqi.containsKey(pollutant)) {
            Map<String, Object> pollutantData = (Map<String, Object>) iaqi.get(pollutant);
            return (Double) pollutantData.get("v");
        }
        return 0.0;
    }

    /**
     * Check if AQI indicates hazardous conditions
     */
    public boolean isHazardousAQI(Double latitude, Double longitude) {
        Map<String, Object> aqiData = getAirQualityIndex(latitude, longitude);
        Integer aqi = (Integer) aqiData.get("aqi");
        return aqi != null && aqi > 150; // Unhealthy or worse
    }

    /**
     * Get AQI impact multiplier for insurance premium
     */
    public BigDecimal getAQIMultiplier(Double latitude, Double longitude) {
        Map<String, Object> aqiData = getAirQualityIndex(latitude, longitude);
        Integer aqi = (Integer) aqiData.get("aqi");

        if (aqi == null) return BigDecimal.ONE;

        if (aqi <= 50) return BigDecimal.valueOf(0.9);    // Good - 10% discount
        if (aqi <= 100) return BigDecimal.ONE;            // Moderate - no change
        if (aqi <= 150) return BigDecimal.valueOf(1.1);   // Unhealthy for sensitive - 10% increase
        if (aqi <= 200) return BigDecimal.valueOf(1.2);   // Unhealthy - 20% increase
        if (aqi <= 300) return BigDecimal.valueOf(1.3);   // Very unhealthy - 30% increase
        return BigDecimal.valueOf(1.5);                   // Hazardous - 50% increase
    }
}