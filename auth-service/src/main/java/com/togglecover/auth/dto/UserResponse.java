package com.togglecover.auth.dto;

import com.togglecover.auth.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String id;
    private String phone;
    private String name;
    private String email;
    private User.UserRole role;
    private User.UserStatus status;
    private Integer age;
    private String city;
    private String state;
    private List<String> gigPlatforms;
    private User.HealthDeclaration healthDeclaration;
    private User.KYCStatus kycStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastLoginAt;
}