package com.togglecover.insurance.dto;

import com.togglecover.insurance.model.InsurancePolicy;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class InsurancePolicyDTO {
    private String id;
    private String userId;
    private String policyNumber;
    private String masterPolicyNumber;
    private InsurancePolicy.PolicyType policyType;
    private InsurancePolicy.PolicyStatus policyStatus;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal sumInsured;
    private BigDecimal basePremium;
    private List<InsurancePolicy.Coverage> coverages;
    private List<InsurancePolicy.Exclusion> exclusions;
    private List<InsurancePolicy.Claim> claims;
    private Integer claimsCount;
    private BigDecimal totalClaimsPaid;
    private InsurancePolicy.RenewalInfo renewalInfo;
    private List<InsurancePolicy.Endorsement> endorsements;
    private String insurancePartnerId;
    private String tpaId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}