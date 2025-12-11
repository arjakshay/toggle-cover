package com.togglecover.user.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "daily_toggles")
@CompoundIndex(def = "{'userId': 1, 'date': 1}", unique = true)
public class DailyToggle {
    @Id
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
}