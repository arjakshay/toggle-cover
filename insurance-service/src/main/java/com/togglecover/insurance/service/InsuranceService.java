package com.togglecover.insurance.service;

import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.insurance.dto.ClaimRequest;
import com.togglecover.insurance.dto.InsurancePolicyDTO;
import com.togglecover.insurance.model.InsurancePolicy;
import com.togglecover.insurance.repository.InsurancePolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InsuranceService {

    private final InsurancePolicyRepository policyRepository;
    private final ModelMapper modelMapper;
    private final PremiumCalculator premiumCalculator;
    private final HospitalNetworkService hospitalNetworkService;

    public InsurancePolicyDTO getActivePolicy(String userId) {
        InsurancePolicy policy = policyRepository.findByUserIdAndPolicyStatus(
                        userId, InsurancePolicy.PolicyStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active policy found"));

        return modelMapper.map(policy, InsurancePolicyDTO.class);
    }

    @Transactional
    public InsurancePolicyDTO createDailyPolicy(String userId, BigDecimal sumInsured) {
        // Check if active policy exists
        policyRepository.findByUserIdAndPolicyStatus(
                        userId, InsurancePolicy.PolicyStatus.ACTIVE)
                .ifPresent(policy -> {
                    throw new IllegalStateException("Active policy already exists");
                });

        BigDecimal basePremium = premiumCalculator.calculateBasePremium(sumInsured);

        InsurancePolicy policy = InsurancePolicy.builder()
                .userId(userId)
                .policyNumber(generatePolicyNumber())
                .policyType(InsurancePolicy.PolicyType.DAILY_MICRO)
                .policyStatus(InsurancePolicy.PolicyStatus.ACTIVE)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusYears(1)) // Annual master policy
                .sumInsured(sumInsured)
                .basePremium(basePremium)
                .coverages(getDefaultCoverages(sumInsured))
                .exclusions(getDefaultExclusions())
                .claims(new ArrayList<>())
                .claimsCount(0)
                .totalClaimsPaid(BigDecimal.ZERO)
                .renewalInfo(InsurancePolicy.RenewalInfo.builder()
                        .autoRenew(true)
                        .nextRenewalDate(LocalDate.now().plusYears(1))
                        .renewalPremium(basePremium)
                        .renewalCount(0)
                        .build())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        policy = policyRepository.save(policy);

        log.info("Created daily micro policy for user: {}, policy: {}",
                userId, policy.getPolicyNumber());

        return modelMapper.map(policy, InsurancePolicyDTO.class);
    }

    @Transactional
    public InsurancePolicyDTO fileClaim(String userId, ClaimRequest request) {
        InsurancePolicy policy = policyRepository.findByUserIdAndPolicyStatus(
                        userId, InsurancePolicy.PolicyStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active policy found"));

        // Verify coverage for the claim type
        boolean isCovered = verifyCoverage(policy, request.getClaimType(), request.getAmount());
        if (!isCovered) {
            throw new RuntimeException("Claim type not covered or exceeds limits");
        }

        // Check if hospital is in network
        boolean isNetworkHospital = hospitalNetworkService.isNetworkHospital(
                request.getHospitalId());

        String claimId = generateClaimId();

        InsurancePolicy.Claim claim = InsurancePolicy.Claim.builder()
                .claimId(claimId)
                .type(request.getClaimType())
                .claimedAmount(request.getAmount())
                .approvedAmount(isNetworkHospital ? request.getAmount() :
                        calculateApprovedAmount(request.getAmount()))
                .status(InsurancePolicy.ClaimStatus.SUBMITTED)
                .incidentDate(request.getIncidentDate())
                .claimDate(LocalDate.now())
                .hospitalName(request.getHospitalName())
                .diagnosis(request.getDiagnosis())
                .documents(String.join(",", request.getDocumentUrls()))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        policy.getClaims().add(claim);
        policy.setClaimsCount(policy.getClaimsCount() + 1);
        policy.setUpdatedAt(LocalDateTime.now());

        policy = policyRepository.save(policy);

        // Publish claim event for processing
        // kafkaTemplate.send("claim-events", new ClaimEvent(claimId, userId, request));

        log.info("Claim filed for user: {}, claimId: {}, amount: {}",
                userId, claimId, request.getAmount());

        return modelMapper.map(policy, InsurancePolicyDTO.class);
    }

    @Transactional
    public InsurancePolicyDTO updateClaimStatus(String claimId,
                                                InsurancePolicy.ClaimStatus status, String remarks) {
        InsurancePolicy policy = policyRepository.findByClaimId(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

        InsurancePolicy.Claim claim = policy.getClaims().stream()
                .filter(c -> c.getClaimId().equals(claimId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

        claim.setStatus(status);
        claim.setUpdatedAt(LocalDateTime.now());

        if (status == InsurancePolicy.ClaimStatus.PAID) {
            policy.setTotalClaimsPaid(
                    policy.getTotalClaimsPaid().add(claim.getApprovedAmount())
            );
        }

        policy.setUpdatedAt(LocalDateTime.now());
        policy = policyRepository.save(policy);

        log.info("Claim {} status updated to: {}", claimId, status);

        return modelMapper.map(policy, InsurancePolicyDTO.class);
    }

    public List<InsurancePolicyDTO> getUserClaims(String userId) {
        List<InsurancePolicy> policies = policyRepository.findByUserId(userId);

        return policies.stream()
                .filter(policy -> policy.getClaims() != null && !policy.getClaims().isEmpty())
                .flatMap(policy -> policy.getClaims().stream()
                        .map(claim -> {
                            InsurancePolicyDTO dto = modelMapper.map(policy, InsurancePolicyDTO.class);
                            dto.setClaims(List.of(claim));
                            return dto;
                        }))
                .collect(Collectors.toList());
    }

    public InsurancePolicyDTO getClaimDetails(String claimId) {
        InsurancePolicy policy = policyRepository.findByClaimId(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

        InsurancePolicy.Claim claim = policy.getClaims().stream()
                .filter(c -> c.getClaimId().equals(claimId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

        InsurancePolicyDTO dto = modelMapper.map(policy, InsurancePolicyDTO.class);
        dto.setClaims(List.of(claim));

        return dto;
    }

    private String generatePolicyNumber() {
        return "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String generateClaimId() {
        return "CL" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

    private List<InsurancePolicy.Coverage> getDefaultCoverages(BigDecimal sumInsured) {
        List<InsurancePolicy.Coverage> coverages = new ArrayList<>();

        coverages.add(InsurancePolicy.Coverage.builder()
                .type("HOSPITALIZATION")
                .coverageAmount(sumInsured)
                .sublimit(sumInsured.multiply(BigDecimal.valueOf(0.8)))
                .description("Hospitalization expenses")
                .conditions(List.of("Minimum 24 hours hospitalization", "Pre-existing conditions excluded"))
                .build());

        coverages.add(InsurancePolicy.Coverage.builder()
                .type("OPD")
                .coverageAmount(BigDecimal.valueOf(500))
                .sublimit(BigDecimal.valueOf(500))
                .description("Outpatient department expenses")
                .conditions(List.of("Per day limit: ₹500", "Medicine bills only"))
                .build());

        coverages.add(InsurancePolicy.Coverage.builder()
                .type("ACCIDENT")
                .coverageAmount(sumInsured)
                .sublimit(sumInsured)
                .description("Accidental death and disability")
                .conditions(List.of("Coverage only when toggle is ON", "24x7 coverage"))
                .build());

        return coverages;
    }

    private List<InsurancePolicy.Exclusion> getDefaultExclusions() {
        List<InsurancePolicy.Exclusion> exclusions = new ArrayList<>();

        exclusions.add(InsurancePolicy.Exclusion.builder()
                .code("EX001")
                .description("Pre-existing diseases")
                .category("HEALTH")
                .build());

        exclusions.add(InsurancePolicy.Exclusion.builder()
                .code("EX002")
                .description("Suicide or self-inflicted injury")
                .category("BEHAVIORAL")
                .build());

        exclusions.add(InsurancePolicy.Exclusion.builder()
                .code("EX003")
                .description("War or nuclear risks")
                .category("EXTERNAL")
                .build());

        exclusions.add(InsurancePolicy.Exclusion.builder()
                .code("EX004")
                .description("Under influence of drugs/alcohol")
                .category("BEHAVIORAL")
                .build());

        return exclusions;
    }

    private boolean verifyCoverage(InsurancePolicy policy, String claimType, BigDecimal amount) {
        return policy.getCoverages().stream()
                .anyMatch(coverage ->
                        coverage.getType().equals(claimType) &&
                                amount.compareTo(coverage.getSublimit()) <= 0);
    }

    private BigDecimal calculateApprovedAmount(BigDecimal claimedAmount) {
        // Apply co-payment for non-network hospitals (20%)
        return claimedAmount.multiply(BigDecimal.valueOf(0.8));
    }
}