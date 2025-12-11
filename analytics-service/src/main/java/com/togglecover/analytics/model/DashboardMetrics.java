package com.togglecover.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "dashboard_metrics")
public class DashboardMetrics {
    @Id
    private String id;

    private LocalDate date;
    private String period; // DAILY, WEEKLY, MONTHLY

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

    // Partner metrics
    private Map<String, PartnerMetrics> partnerMetrics;

    // Risk metrics
    private Map<String, Double> riskFactors;
    private Integer highRiskUsers;
    private Integer anomalyCount;

    private LocalDateTime calculatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartnerMetrics {
        private Integer totalWorkers;
        private Integer activeWorkers;
        private Double activationRate;
        private BigDecimal totalSubsidy;
        private Integer totalClaims;
        private BigDecimal claimsAmount;
        private Double healthScore;
    }
}