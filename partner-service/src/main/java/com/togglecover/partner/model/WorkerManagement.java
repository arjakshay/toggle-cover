package com.togglecover.partner.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "worker_management")
@CompoundIndex(def = "{'partnerId': 1, 'workerId': 1}", unique = true)
public class WorkerManagement {
    @Id
    private String id;

    private String partnerId;
    private String workerId;
    private String userId; // Reference to user service

    private String workerCode;
    private String fullName;
    private String phone;
    private String email;

    private String department;
    private String designation;
    private String employmentType; // FULL_TIME, PART_TIME, CONTRACT, GIG

    private LocalDate joiningDate;
    private LocalDate terminationDate;

    private WorkerStatus status;
    private WorkZone zone;

    private ShiftDetails shiftDetails;
    private PerformanceMetrics performanceMetrics;
    private CoverageMetrics coverageMetrics;

    private BigDecimal subsidyAmount;
    private BigDecimal totalSubsidyProvided;

    private List<String> tags;
    private Map<String, Object> metadata;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkZone {
        private String zoneId;
        private String zoneName;
        private String city;
        private String state;
        private List<Double> coordinates; // Polygon coordinates
        private String supervisorId;
        private Integer workerCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShiftDetails {
        private String shiftId;
        private String shiftType; // MORNING, EVENING, NIGHT, FLEXI
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer workingDays; // Bitmask: 1=Mon, 2=Tue, 4=Wed, etc.
        private Boolean isAutoToggleEnabled;
        private LocalDateTime autoToggleStart;
        private LocalDateTime autoToggleEnd;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PerformanceMetrics {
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
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CoverageMetrics {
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

    public enum WorkerStatus {
        ACTIVE, INACTIVE, ON_LEAVE, TERMINATED, SUSPENDED
    }
}