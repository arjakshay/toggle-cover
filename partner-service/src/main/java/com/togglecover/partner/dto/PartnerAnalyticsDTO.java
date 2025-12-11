package com.togglecover.partner.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class PartnerAnalyticsDTO {

    private String partnerId;
    private String partnerName;

    private LocalDate periodStart;
    private LocalDate periodEnd;

    private Integer totalWorkers;
    private Integer activeWorkers;
    private Integer inactiveWorkers;
    private Integer terminatedWorkers;

    private Double averageCoverage;
    private Double averageHealthScore;

    private BigDecimal totalSubsidy;
    private Integer totalClaims;
    private BigDecimal totalClaimAmount;

    private BigDecimal traditionalPremium;
    private BigDecimal ourPremium;
    private BigDecimal savings;
    private BigDecimal savingsPercentage;

    // Department-wise analytics
    private java.util.Map<String, Integer> departmentDistribution;

    // Zone-wise analytics
    private java.util.Map<String, Integer> zoneDistribution;

    // Claims trend
    private java.util.Map<String, Integer> claimsTrend;

    // Coverage improvement
    private Double coverageImprovement;
    private Double healthScoreImprovement;
}