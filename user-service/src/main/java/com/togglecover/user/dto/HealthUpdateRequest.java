package com.togglecover.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthUpdateRequest {
    private Integer steps;
    private Integer hydrationGlasses;
    private Integer sleepHours;
    private Boolean quizCompleted;
    private String healthActivityType;
    private String activityDetails;
}