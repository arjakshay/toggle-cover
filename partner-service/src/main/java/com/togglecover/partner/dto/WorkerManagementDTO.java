package com.togglecover.partner.dto;

import com.togglecover.partner.model.WorkerManagement;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class WorkerManagementDTO {

    private String id;
    private String partnerId;
    private String workerId;
    private String userId;

    private String workerCode;
    private String fullName;
    private String phone;
    private String email;

    private String department;
    private String designation;
    private String employmentType;

    private LocalDate joiningDate;
    private LocalDate terminationDate;

    private WorkerManagement.WorkerStatus status;
    private WorkZoneDTO zone;

    private ShiftDetailsDTO shiftDetails;
    private PerformanceMetricsDTO performanceMetrics;
    private CoverageMetricsDTO coverageMetrics;

    private BigDecimal subsidyAmount;
    private BigDecimal totalSubsidyProvided;

    private List<String> tags;
    private Map<String, Object> metadata;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // For bulk operations
    private String message;
    private Integer totalAdded;

    @Data
    @Builder
    public static class PerformanceMetricsDTO {
        private Integer totalDeliveries;
        private Integer completedDeliveries;
        private Integer cancelledDeliveries;
        private BigDecimal averageRating;
        private Integer attendancePercentage;
        private Integer onTimePercentage;
        private LocalDateTime lastActive;
    }

    @Data
    @Builder
    public static class CoverageMetricsDTO {
        private Integer totalDays;
        private Integer coveredDays;
        private Double coveragePercentage;
        private Integer currentStreak;
        private Integer longestStreak;
        private BigDecimal totalPremiumPaid;
        private BigDecimal totalSubsidyUsed;
        private Integer totalClaims;
        private BigDecimal totalClaimAmount;
        private Integer healthScore;
        private Integer healthPoints;
    }
}