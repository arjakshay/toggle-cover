package com.togglecover.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyToggleDTO {
    private String id;
    private String userId;
    private LocalDate date;

    private Boolean isActive;
    private LocalDateTime toggledOnAt;
    private LocalDateTime toggledOffAt;

    private String toggledOnLocation;
    private Double toggledOnLat;
    private Double toggledOnLng;

    private String toggledOffLocation;
    private Double toggledOffLat;
    private Double toggledOffLng;

    private Double premiumAmount;
    private String premiumReason; // BASE, WEATHER, LOCATION, HEALTH_SCORE

    private String weatherCondition;
    private Double temperature;
    private Integer airQualityIndex;

    private Integer healthScore;
    private Integer healthPointsEarned;

    private Boolean isAutoToggled;
    private String shiftPlatform;
    private String shiftTiming;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Calculated fields
    private Double coverageAmount;
    private String coverageStatus;
    private Integer streakDays;
}