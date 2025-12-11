package com.togglecover.insurance.repository;

import com.togglecover.insurance.model.InsurancePolicy;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InsurancePolicyRepository extends MongoRepository<InsurancePolicy, String> {

    Optional<InsurancePolicy> findByUserIdAndPolicyStatus(String userId, InsurancePolicy.PolicyStatus status);

    List<InsurancePolicy> findByUserId(String userId);

    @Query("{ 'claims.claimId': ?0 }")
    Optional<InsurancePolicy> findByClaimId(String claimId);

    Optional<InsurancePolicy> findByPolicyNumber(String policyNumber);

    List<InsurancePolicy> findByPolicyStatus(InsurancePolicy.PolicyStatus status);

    List<InsurancePolicy> findByEndDateBeforeAndPolicyStatus(LocalDate date, InsurancePolicy.PolicyStatus status);

    @Query("{ 'userId': ?0, 'policyType': ?1, 'policyStatus': 'ACTIVE' }")
    Optional<InsurancePolicy> findActivePolicyByType(String userId, InsurancePolicy.PolicyType policyType);
}