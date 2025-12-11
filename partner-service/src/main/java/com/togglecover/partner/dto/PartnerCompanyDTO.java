package com.togglecover.partner.dto;

import com.togglecover.partner.model.PartnerCompany;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class PartnerCompanyDTO {

    private String id;
    private String companyId;
    private String name;
    private String displayName;
    private String description;
    private String email;
    private String phone;
    private String website;
    private String logoUrl;

    private AddressDTO address;
    private ContactPersonDTO contactPerson;

    private PartnerCompany.PartnerTier tier;
    private PartnerCompany.PartnerStatus status;

    private PartnershipDetailsDTO partnershipDetails;
    private FinancialDetailsDTO financialDetails;
    private IntegrationDetailsDTO integrationDetails;

    private List<PartnerCompany.Employee> employees;
    private List<PartnerCompany.Department> departments;

    private Map<String, Object> settings;
    private Map<String, Object> metadata;

    private LocalDateTime partnershipStartDate;
    private LocalDateTime partnershipEndDate;

    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    public static class PartnershipDetailsDTO {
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
    public static class FinancialDetailsDTO {
        private String billingCycle;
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
    public static class IntegrationDetailsDTO {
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
}