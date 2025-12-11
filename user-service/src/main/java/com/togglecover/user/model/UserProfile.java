package com.togglecover.user.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "user_profiles")
public class UserProfile {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    // Personal Information
    private String fullName;
    private String phone;  // Added mobile number
    private LocalDate dateOfBirth;
    private Integer age;
    private String gender;
    private String email;

    // Address
    private Address address;

    @Builder.Default
    private List<FamilyMember> familyMembers = new ArrayList<>();

    // Professional Information
    @Builder.Default
    private List<String> gigPlatforms = new ArrayList<>();
    private String primaryPlatform;
    private Integer yearsOfExperience;

    // Health Information
    private HealthMetrics healthMetrics;
    private DailyStats dailyStats;

    @Builder.Default
    private List<HealthActivity> healthActivities = new ArrayList<>();

    // KYC Information
    private String aadhaarNumber;
    private String panNumber;
    private KYCStatus kycStatus;
    private LocalDateTime kycVerifiedAt;

    // Documents
    @Builder.Default
    private List<Document> documents = new ArrayList<>();

    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Address {
        private String street;
        private String city;
        private String state;
        private String pincode;
        private String country;
        private Double latitude;
        private Double longitude;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FamilyMember {
        private String name;
        private String relationship;
        private Integer age;
        private Boolean isDependent;
        private Boolean hasCoverage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthMetrics {
        private Integer heightCm;
        private Double weightKg;
        private Double bmi;
        private Boolean smokes;
        private Boolean drinksAlcohol;
        private Boolean hasChronicIllness;
        private String chronicIllnessDetails;
        private Boolean hospitalizedLastYear;
        private String hospitalizationDetails;
        private String bloodGroup;

        @Builder.Default
        private List<String> allergies = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyStats {
        @Builder.Default
        private Integer dailyStepGoal = 8000;

        @Builder.Default
        private Integer currentSteps = 0;

        @Builder.Default
        private Integer hydrationGoal = 8;

        @Builder.Default
        private Integer currentHydration = 0;

        @Builder.Default
        private Integer sleepGoalHours = 8;

        @Builder.Default
        private Integer currentSleepHours = 0;

        @Builder.Default
        private Integer dailyHealthPoints = 0;

        @Builder.Default
        private Integer totalHealthPoints = 0;

        private LocalDate lastUpdated;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthActivity {
        private String type; // STEPS, HYDRATION, QUIZ, CHECKUP, WORKOUT
        private Integer points;
        private LocalDateTime completedAt;
        private String details;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Document {
        private String type; // AADHAAR, PAN, SELFIE, ADDRESS_PROOF
        private String documentNumber;
        private String documentUrl;
        private String verificationStatus;
        private LocalDateTime uploadedAt;
        private LocalDateTime verifiedAt;
    }

    public enum KYCStatus {
        PENDING, SUBMITTED, VERIFIED, REJECTED
    }
}