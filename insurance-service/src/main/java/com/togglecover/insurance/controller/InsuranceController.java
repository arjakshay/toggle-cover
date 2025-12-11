package com.togglecover.insurance.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.insurance.dto.ClaimRequest;
import com.togglecover.insurance.dto.InsurancePolicyDTO;
import com.togglecover.insurance.model.InsurancePolicy;
import com.togglecover.insurance.service.InsuranceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
@Tag(name = "Insurance", description = "Insurance policy and claims management")
public class InsuranceController {

    private final InsuranceService insuranceService;

    @Operation(summary = "Get active policy")
    @GetMapping("/policy/active")
    public ResponseEntity<ApiResponse<InsurancePolicyDTO>> getActivePolicy(
            @RequestHeader("X-User-Id") String userId) {
        InsurancePolicyDTO policy = insuranceService.getActivePolicy(userId);
        return ResponseEntity.ok(ApiResponse.success(policy));
    }

    @Operation(summary = "Create daily micro policy")
    @PostMapping("/policy/daily")
    public ResponseEntity<ApiResponse<InsurancePolicyDTO>> createDailyPolicy(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam BigDecimal sumInsured) {
        InsurancePolicyDTO policy = insuranceService.createDailyPolicy(userId, sumInsured);
        return ResponseEntity.ok(ApiResponse.success("Policy created successfully", policy));
    }

    @Operation(summary = "File a claim")
    @PostMapping("/claims")
    public ResponseEntity<ApiResponse<InsurancePolicyDTO>> fileClaim(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody ClaimRequest request) {
        InsurancePolicyDTO policy = insuranceService.fileClaim(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Claim filed successfully", policy));
    }

    @Operation(summary = "Get claim details")
    @GetMapping("/claims/{claimId}")
    public ResponseEntity<ApiResponse<InsurancePolicyDTO>> getClaimDetails(
            @PathVariable String claimId) {
        InsurancePolicyDTO policy = insuranceService.getClaimDetails(claimId);
        return ResponseEntity.ok(ApiResponse.success(policy));
    }

    @Operation(summary = "Get user claims history")
    @GetMapping("/claims/history")
    public ResponseEntity<ApiResponse<List<InsurancePolicyDTO>>> getUserClaims(
            @RequestHeader("X-User-Id") String userId) {
        List<InsurancePolicyDTO> claims = insuranceService.getUserClaims(userId);
        return ResponseEntity.ok(ApiResponse.success(claims));
    }

    @Operation(summary = "Update claim status (Admin only)")
    @PutMapping("/claims/{claimId}/status")
    public ResponseEntity<ApiResponse<InsurancePolicyDTO>> updateClaimStatus(
            @PathVariable String claimId,
            @RequestParam InsurancePolicy.ClaimStatus status,
            @RequestParam(required = false) String remarks) {
        InsurancePolicyDTO policy = insuranceService.updateClaimStatus(claimId, status, remarks);
        return ResponseEntity.ok(ApiResponse.success("Claim status updated", policy));
    }
}