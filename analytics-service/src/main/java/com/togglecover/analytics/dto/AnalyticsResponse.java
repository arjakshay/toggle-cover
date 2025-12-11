package com.togglecover.analytics.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
public class AnalyticsResponse {
    private LocalDate periodStart;
    private LocalDate periodEnd;

    // User metrics
    private Integer totalUsers;
    private Integer activeUsers;
    private Integer newUsers;
    private Integer churnedUsers;

    // Toggle metrics
    private Integer totalToggles;
    private Integer activeToggles;
    private Double toggleActivationRate;
    private Map<String, Integer> toggleByHour;
    private Map<String, Double> toggleByLocation;

    // Financial metrics
    private BigDecimal totalPremiumCollected;
    private BigDecimal totalClaimsPaid;
    private BigDecimal averagePremiumPerUser;
    private BigDecimal claimsRatio;

    // Health metrics
    private Double averageHealthScore;
    private Integer totalHealthPoints;
    private Map<String, Integer> healthActivities;

    // Partner metrics (simplified)
    private Map<String, Object> partnerSummary;

    // Risk metrics
    private Map<String, Double> riskFactors;
    private Integer highRiskUsers;
    private Integer anomalyCount;

    // Additional metrics
    private Integer totalSessions;
    private Double averageSessionDuration;
    private Map<String, Integer> userDistributionByPlatform;
}