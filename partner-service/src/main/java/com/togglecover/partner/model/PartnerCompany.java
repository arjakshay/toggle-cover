package com.togglecover.partner.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "partner_companies")
public class PartnerCompany {
    @Id
    private String id;

    @Indexed(unique = true)
    private String companyId; // SWIGGY, ZEPTO, UBER, etc.

    private String name;
    private String displayName;
    private String description;

    @Indexed(unique = true)
    private String email;

    private String phone;
    private String website;
    private String logoUrl;

    private Address address;
    private ContactPerson contactPerson;

    private PartnerTier tier;
    private PartnerStatus status;

    private PartnershipDetails partnershipDetails;
    private FinancialDetails financialDetails;
    private IntegrationDetails integrationDetails;

    private List<Employee> employees;
    private List<Department> departments;

    private Map<String, Object> settings;
    private Map<String, Object> metadata;

    private LocalDateTime partnershipStartDate;
    private LocalDateTime partnershipEndDate;

    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Address {
        private String street;
        private String city;
        private String state;
        private String country;
        private String pincode;
        private Double latitude;
        private Double longitude;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactPerson {
        private String name;
        private String designation;
        private String email;
        private String phone;
        private String department;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartnershipDetails {
        private String agreementId;
        private LocalDateTime agreementDate;
        private LocalDateTime renewalDate;
        private String contractUrl;
        private List<String> terms;
        private BigDecimal referralFeePercentage;
        private BigDecimal minimumGuarantee;
        private String paymentTerms;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FinancialDetails {
        private String billingCycle; // MONTHLY, QUARTERLY
        private LocalDateTime nextBillingDate;
        private BigDecimal totalBilled;
        private BigDecimal totalPaid;
        private BigDecimal outstandingBalance;
        private String taxId;
        private String gstNumber;
        private String bankAccountNumber;
        private String bankName;
        private String ifscCode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IntegrationDetails {
        private String apiKey;
        private String secretKey;
        private String webhookUrl;
        private String authToken;
        private LocalDateTime tokenExpiry;
        private Boolean isApiEnabled;
        private Boolean isWebhookEnabled;
        private Boolean isSsoEnabled;
        private String ssoUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Employee {
        private String employeeId;
        private String name;
        private String email;
        private String phone;
        private String department;
        private EmployeeRole role;
        private Boolean isActive;
        private LocalDateTime joinedAt;
        private LocalDateTime lastLoginAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Department {
        private String departmentId;
        private String name;
        private String description;
        private List<String> permissions;
        private Integer employeeCount;
    }

    public enum PartnerTier {
        BASIC, PRO, ENTERPRISE, PREMIUM
    }

    public enum PartnerStatus {
        PENDING, ACTIVE, SUSPENDED, TERMINATED
    }

    public enum EmployeeRole {
        ADMIN, HR_MANAGER, OPERATIONS, FINANCE, VIEWER
    }
}