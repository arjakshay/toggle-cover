package com.togglecover.auth.controller;

import com.togglecover.auth.dto.*;
import com.togglecover.auth.service.AuthService;
import com.togglecover.auth.service.OTPService;
import com.togglecover.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication endpoints")
public class AuthController {

    private final AuthService authService;
    private final OTPService otpService;

    @Operation(summary = "Send OTP")
    @PostMapping("/otp/send")
    public ResponseEntity<ApiResponse<String>> sendOTP(@RequestParam String phone) {
        String otp = otpService.generateOTP(phone);
        // In production, send OTP via SMS/Email
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully"));
    }

    @Operation(summary = "Verify OTP")
    @PostMapping("/otp/verify")
    public ResponseEntity<ApiResponse<Boolean>> verifyOTP(
            @RequestParam String phone,
            @RequestParam String otp) {
        boolean isValid = otpService.verifyOTP(phone, otp);
        return ResponseEntity.ok(ApiResponse.success("OTP verification completed", isValid));
    }

    @Operation(summary = "Login with OTP")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody AuthRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @Operation(summary = "Register new user")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<LoginResponse>> register(@Valid @RequestBody RegisterRequest request) {
        LoginResponse response = authService.register(
                request.getPhone(),
                request.getName(),
                request.getEmail(),
                request.getPassword()
        );
        return ResponseEntity.ok(ApiResponse.success("Registration successful", response));
    }

    @Operation(summary = "Refresh token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refreshToken(@RequestParam String refreshToken) {
        try {
            TokenRefreshResponse refreshResponse = authService.refreshToken(refreshToken);
            TokenResponse response = TokenResponse.fromRefresh(refreshResponse);
            return ResponseEntity.ok(ApiResponse.success("Token refreshed", response));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.<TokenResponse>error(e.getMessage()));
        }
    }

    @Operation(summary = "Validate token")
    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<Boolean>> validateToken(@RequestParam String token) {
        // Token validation is handled by JwtUtil
        return ResponseEntity.ok(ApiResponse.success(true));
    }

    @Operation(summary = "Logout")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam String deviceId) {
        // Invalidate token on the client side
        // Server-side token invalidation would require token blacklisting
        return ResponseEntity.ok(ApiResponse.success("Logout successful", null));
    }

    @Operation(summary = "Check if OTP can be resent")
    @GetMapping("/otp/can-resend")
    public ResponseEntity<ApiResponse<Boolean>> canResendOTP(@RequestParam String phone) {
        boolean canResend = otpService.canResendOTP(phone);
        return ResponseEntity.ok(ApiResponse.success(canResend));
    }

    @Operation(summary = "Get remaining OTP time")
    @GetMapping("/otp/remaining-time")
    public ResponseEntity<ApiResponse<Integer>> getRemainingOTPTime(@RequestParam String phone) {
        int remainingTime = otpService.getRemainingOTPTime(phone);
        return ResponseEntity.ok(ApiResponse.success(remainingTime));
    }
}