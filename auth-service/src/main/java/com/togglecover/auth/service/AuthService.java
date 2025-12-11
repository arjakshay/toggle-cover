package com.togglecover.auth.service;

import com.togglecover.auth.dto.AuthRequest;
import com.togglecover.auth.dto.LoginResponse;
import com.togglecover.auth.dto.TokenRefreshResponse;
import com.togglecover.auth.dto.UserResponse;
import com.togglecover.auth.model.User;
import com.togglecover.auth.repository.UserRepository;
import com.togglecover.common.dto.JwtToken;
import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.common.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final ModelMapper modelMapper;
    private final OTPService otpService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public LoginResponse login(AuthRequest request) {
        // Verify OTP
        boolean otpValid = otpService.verifyOTP(request.getPhone(), request.getOtp());

        if (!otpValid) {
            throw new RuntimeException("Invalid OTP");
        }

        // Find or create user
        Optional<User> existingUser = userRepository.findByPhone(request.getPhone());
        User user;

        if (existingUser.isPresent()) {
            user = existingUser.get();
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);

            // Generate JWT token
            JwtToken accessToken = jwtUtil.generateToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            // Generate refresh token
            JwtToken refreshToken = jwtUtil.generateRefreshToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            return LoginResponse.builder()
                    .accessToken(accessToken.getToken())
                    .refreshToken(refreshToken.getToken())
                    .tokenType("Bearer")
                    .expiresIn(accessToken.getExpiresIn())
                    .userId(user.getId())
                    .user(modelMapper.map(user, UserResponse.class))
                    .isNewUser(false)
                    .nextStep(getNextStep(user))
                    .build();
        } else {
            // Create new user
            user = User.builder()
                    .phone(request.getPhone())
                    .status(User.UserStatus.ACTIVE)
                    .kycStatus(User.KYCStatus.PENDING)
                    .role(User.UserRole.WORKER)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .lastLoginAt(LocalDateTime.now())
                    .build();

            user = userRepository.save(user);

            // Generate tokens
            JwtToken accessToken = jwtUtil.generateToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            JwtToken refreshToken = jwtUtil.generateRefreshToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            return LoginResponse.builder()
                    .accessToken(accessToken.getToken())
                    .refreshToken(refreshToken.getToken())
                    .tokenType("Bearer")
                    .expiresIn(accessToken.getExpiresIn())
                    .userId(user.getId())
                    .user(modelMapper.map(user, UserResponse.class))
                    .isNewUser(true)
                    .nextStep("KYC")
                    .build();
        }
    }

    @Transactional
    public LoginResponse register(String phone, String name, String email, String password) {
        // Check if user already exists
        if (userRepository.findByPhone(phone).isPresent()) {
            throw new RuntimeException("User already exists with phone: " + phone);
        }

        // Create new user
        User user = User.builder()
                .phone(phone)
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .status(User.UserStatus.ACTIVE)
                .kycStatus(User.KYCStatus.PENDING)
                .role(User.UserRole.WORKER)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .lastLoginAt(LocalDateTime.now())
                .build();

        user = userRepository.save(user);

        // Generate tokens
        JwtToken accessToken = jwtUtil.generateToken(
                user.getId(),
                user.getPhone(),
                user.getRole().name()
        );

        JwtToken refreshToken = jwtUtil.generateRefreshToken(
                user.getId(),
                user.getPhone(),
                user.getRole().name()
        );

        return LoginResponse.builder()
                .accessToken(accessToken.getToken())
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(accessToken.getExpiresIn())
                .userId(user.getId())
                .user(modelMapper.map(user, UserResponse.class))
                .isNewUser(true)
                .nextStep("KYC")
                .build();
    }

    @Transactional
    public TokenRefreshResponse refreshToken(String refreshToken) {
        try {
            // Validate refresh token
            JwtToken validatedToken = jwtUtil.validateToken(refreshToken);

            // Ensure it's a refresh token
            if (!"REFRESH".equals(validatedToken.getTokenType())) {
                throw new RuntimeException("Invalid token type. Expected refresh token.");
            }

            // Get user details
            User user = userRepository.findById(validatedToken.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            // Generate new access token
            JwtToken newAccessToken = jwtUtil.generateToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            // Generate new refresh token
            JwtToken newRefreshToken = jwtUtil.generateRefreshToken(
                    user.getId(),
                    user.getPhone(),
                    user.getRole().name()
            );

            return TokenRefreshResponse.builder()
                    .accessToken(newAccessToken.getToken())
                    .refreshToken(newRefreshToken.getToken())
                    .tokenType("Bearer")
                    .expiresIn(newAccessToken.getExpiresIn())
                    .userId(user.getId())
                    .user(modelMapper.map(user, UserResponse.class))
                    .build();

        } catch (Exception e) {
            log.error("Token refresh failed: {}", e.getMessage());
            throw new RuntimeException("Token refresh failed: " + e.getMessage());
        }
    }

    private String getNextStep(User user) {
        if (user.getKycStatus() == User.KYCStatus.PENDING) {
            return "KYC";
        } else if (user.getGigPlatforms() == null || user.getGigPlatforms().isEmpty()) {
            return "GIG_PLATFORM_SELECTION";
        } else if (user.getHealthDeclaration() == null) {
            return "HEALTH_DECLARATION";
        } else {
            return "DASHBOARD";
        }
    }
}