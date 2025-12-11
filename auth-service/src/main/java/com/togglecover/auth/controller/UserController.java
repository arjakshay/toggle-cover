package com.togglecover.auth.controller;

import com.togglecover.auth.dto.UpdateProfileRequest;
import com.togglecover.auth.dto.UserResponse;
import com.togglecover.auth.model.User;
import com.togglecover.auth.service.UserService;
import com.togglecover.common.dto.ApiResponse;
import com.togglecover.common.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "User management endpoints")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Get current user profile")
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUserProfile() {
        String userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @Operation(summary = "Get user by ID")
    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable String userId) {
        UserResponse user = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @Operation(summary = "Get user by phone")
    @GetMapping("/phone/{phone}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByPhone(@PathVariable String phone) {
        UserResponse user = userService.getUserByPhone(phone);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @Operation(summary = "Update user profile")
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserProfile(
            @Valid @RequestBody UpdateProfileRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.updateUserProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", user));
    }

    @Operation(summary = "Update user role (Admin only)")
    @PutMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserRole(
            @PathVariable String userId,
            @RequestParam User.UserRole role) {
        UserResponse user = userService.updateUserRole(userId, role);
        return ResponseEntity.ok(ApiResponse.success("User role updated", user));
    }

    @Operation(summary = "Update user status (Admin only)")
    @PutMapping("/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable String userId,
            @RequestParam User.UserStatus status) {
        UserResponse user = userService.updateUserStatus(userId, status);
        return ResponseEntity.ok(ApiResponse.success("User status updated", user));
    }

    @Operation(summary = "Update KYC status")
    @PutMapping("/kyc")
    public ResponseEntity<ApiResponse<UserResponse>> updateKYCStatus(
            @RequestParam User.KYCStatus kycStatus) {
        String userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.updateKYCStatus(userId, kycStatus);
        return ResponseEntity.ok(ApiResponse.success("KYC status updated", user));
    }

    @Operation(summary = "Update health declaration")
    @PutMapping("/health-declaration")
    public ResponseEntity<ApiResponse<UserResponse>> updateHealthDeclaration(
            @RequestBody User.HealthDeclaration healthDeclaration) {
        String userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.updateHealthDeclaration(userId, healthDeclaration);
        return ResponseEntity.ok(ApiResponse.success("Health declaration updated", user));
    }

    @Operation(summary = "Change password")
    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword) {
        String userId = SecurityUtils.getCurrentUserId();
        userService.changePassword(userId, currentPassword, newPassword);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully", null));
    }

    @Operation(summary = "Get users by role (Admin only)")
    @GetMapping("/role/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersByRole(@PathVariable User.UserRole role) {
        List<UserResponse> users = userService.getUsersByRole(role);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @Operation(summary = "Get users by status (Admin only)")
    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersByStatus(@PathVariable User.UserStatus status) {
        List<UserResponse> users = userService.getUsersByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @Operation(summary = "Get users by gig platform (Admin only)")
    @GetMapping("/platform/{gigPlatform}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersByGigPlatform(@PathVariable String gigPlatform) {
        List<UserResponse> users = userService.getUsersByGigPlatform(gigPlatform);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @Operation(summary = "Delete user (Admin only)")
    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable String userId) {
        userService.deleteUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User deleted successfully", null));
    }
}