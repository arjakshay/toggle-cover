package com.togglecover.auth.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TokenResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private String userId;
    private UserResponse user;
    private boolean isNewUser;
    private String nextStep;

    // Factory methods
    public static TokenResponse fromLogin(LoginResponse loginResponse) {
        return TokenResponse.builder()
                .accessToken(loginResponse.getAccessToken())
                .refreshToken(loginResponse.getRefreshToken())
                .tokenType(loginResponse.getTokenType())
                .expiresIn(loginResponse.getExpiresIn())
                .userId(loginResponse.getUserId())
                .user(loginResponse.getUser())
                .isNewUser(loginResponse.isNewUser())
                .nextStep(loginResponse.getNextStep())
                .build();
    }

    public static TokenResponse fromRefresh(TokenRefreshResponse refreshResponse) {
        return TokenResponse.builder()
                .accessToken(refreshResponse.getAccessToken())
                .refreshToken(refreshResponse.getRefreshToken())
                .tokenType(refreshResponse.getTokenType())
                .expiresIn(refreshResponse.getExpiresIn())
                .userId(refreshResponse.getUserId())
                .user(refreshResponse.getUser())
                .isNewUser(false) // Refresh always for existing users
                .nextStep("DASHBOARD") // Default for refresh
                .build();
    }
}