package com.togglecover.user.dto;

import com.togglecover.user.model.UserProfile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {
    private String id;
    private String userId;

    // Personal Information
    private String fullName;
    private String phone;  // Added mobile number
    private LocalDate dateOfBirth;
    private Integer age;
    private String gender;
    private String email;

    // Address
    private UserProfile.Address address;

    // Family Information
    private List<UserProfile.FamilyMember> familyMembers;

    // Professional Information
    private List<String> gigPlatforms;
    private String primaryPlatform;
    private Integer yearsOfExperience;

    // Health Information
    private UserProfile.HealthMetrics healthMetrics;
    private UserProfile.DailyStats dailyStats;
    private List<UserProfile.HealthActivity> healthActivities;

    // KYC Information
    private String aadhaarNumber;
    private String panNumber;
    private UserProfile.KYCStatus kycStatus;
    private LocalDateTime kycVerifiedAt;

    // Documents
    private List<UserProfile.Document> documents;

    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Calculated fields
    private Integer healthScore;
    private Integer totalHealthPoints;
    private Integer currentStreak;
    private Double averageDailySteps;
}