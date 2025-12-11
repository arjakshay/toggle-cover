package com.togglecover.user.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.user.dto.UserProfileDTO;
import com.togglecover.user.dto.UserProfileUpdateDTO;
import com.togglecover.user.model.UserProfile;
import com.togglecover.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Profiles", description = "User profile management endpoints")
public class UserProfileController {

    private final UserProfileService userProfileService;

    @Operation(summary = "Get user profile")
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> getProfile(
            @RequestHeader("X-User-Id") String userId) {
        UserProfileDTO profile = userProfileService.getProfile(userId);
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    @Operation(summary = "Update user profile")
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateProfile(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody UserProfileUpdateDTO updateDTO) {
        UserProfileDTO profile = userProfileService.createOrUpdateProfile(userId, updateDTO);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", profile));
    }

    @Operation(summary = "Update KYC status")
    @PutMapping("/profile/kyc")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateKYC(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam UserProfile.KYCStatus status,
            @RequestParam(required = false) String documentUrl) {
        UserProfileDTO profile = userProfileService.updateKYC(userId, status, documentUrl);
        return ResponseEntity.ok(ApiResponse.success("KYC status updated", profile));
    }

    @Operation(summary = "Add family member")
    @PostMapping("/profile/family")
    public ResponseEntity<ApiResponse<UserProfileDTO>> addFamilyMember(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody UserProfile.FamilyMember member) {
        UserProfileDTO profile = userProfileService.addFamilyMember(userId, member);
        return ResponseEntity.ok(ApiResponse.success("Family member added", profile));
    }

    @Operation(summary = "Update health metrics")
    @PutMapping("/profile/health")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateHealthMetrics(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody UserProfile.HealthMetrics metrics) {
        UserProfileDTO profile = userProfileService.updateHealthMetrics(userId, metrics);
        return ResponseEntity.ok(ApiResponse.success("Health metrics updated", profile));
    }

    @Operation(summary = "Update daily stats")
    @PutMapping("/profile/stats")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateDailyStats(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody UserProfile.DailyStats stats) {
        UserProfileDTO profile = userProfileService.updateDailyStats(userId, stats);
        return ResponseEntity.ok(ApiResponse.success("Daily stats updated", profile));
    }
}