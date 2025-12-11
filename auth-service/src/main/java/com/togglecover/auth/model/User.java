package com.togglecover.auth.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String phone;

    private String name;
    private String email;
    private String password;

    @Builder.Default
    private UserRole role = UserRole.WORKER;

    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    private Integer age;
    private String city;
    private String state;

    @Builder.Default
    private List<String> gigPlatforms = new ArrayList<>();

    private HealthDeclaration healthDeclaration;
    private KYCStatus kycStatus;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private LocalDateTime lastLoginAt;

    @Builder.Default
    private List<DeviceInfo> devices = new ArrayList<>();

    public enum UserRole {
        WORKER, PARTNER_ADMIN, PARTNER_HR, PARTNER_OPS, SUPER_ADMIN, INSURANCE_ADMIN
    }

    public enum UserStatus {
        PENDING, ACTIVE, SUSPENDED, DELETED
    }

    public enum KYCStatus {
        PENDING, VERIFIED, REJECTED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthDeclaration {
        private Boolean smokes;
        private Boolean hasChronicIllness;
        private Boolean hospitalizedLastYear;
        private LocalDateTime declaredAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeviceInfo {
        private String deviceId;
        private String fcmToken;
        private String deviceType;
        private String osVersion;
        private LocalDateTime lastUsed;
    }
}