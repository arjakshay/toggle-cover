package com.togglecover.insurance.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "insurance_policies")
public class InsurancePolicy {
    @Id
    private String id;

    @Indexed
    private String userId;

    private String policyNumber;
    private String masterPolicyNumber; // For group policies

    private PolicyType policyType;
    private PolicyStatus policyStatus;

    private LocalDate startDate;
    private LocalDate endDate;

    private BigDecimal sumInsured;
    private BigDecimal basePremium;

    private List<Coverage> coverages;
    private List<Exclusion> exclusions;

    private List<Claim> claims;
    private Integer claimsCount;
    private BigDecimal totalClaimsPaid;

    private RenewalInfo renewalInfo;
    private List<Endorsement> endorsements;

    private String insurancePartnerId;
    private String tpaId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Coverage {
        private String type; // HOSPITALIZATION, OPD, ACCIDENT, CRITICAL_ILLNESS
        private BigDecimal coverageAmount;
        private BigDecimal sublimit; // Make sure this field exists
        private String description;
        private List<String> conditions;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Exclusion {
        private String code;
        private String description;
        private String category;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Claim {
        private String claimId;
        private String type;
        private BigDecimal claimedAmount;
        private BigDecimal approvedAmount;
        private ClaimStatus status;
        private LocalDate incidentDate;
        private LocalDate claimDate;
        private String hospitalName;
        private String diagnosis;
        private String documents; // JSON array of document URLs
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RenewalInfo {
        private Boolean autoRenew;
        private LocalDate nextRenewalDate;
        private BigDecimal renewalPremium;
        private Integer renewalCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Endorsement {
        private String endorsementId;
        private String type;
        private String description;
        private LocalDate effectiveDate;
        private BigDecimal premiumChange;
        private String status;
    }

    public enum PolicyType {
        DAILY_MICRO, MONTHLY, ANNUAL, GROUP
    }

    public enum PolicyStatus {
        ACTIVE, PENDING, EXPIRED, CANCELLED, LAPSED
    }

    public enum ClaimStatus {
        DRAFT, SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, PAID
    }
}