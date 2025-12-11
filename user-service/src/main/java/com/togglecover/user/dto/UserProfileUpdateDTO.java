package com.togglecover.user.dto;

import com.togglecover.user.model.UserProfile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileUpdateDTO {

    // Personal Information
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    private String fullName;

    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Indian phone number")
    private String phone;  // Added mobile number

    private LocalDate dateOfBirth;

    @Size(min = 1, max = 10, message = "Gender must be between 1 and 10 characters")
    private String gender;

    @Email(message = "Email should be valid")
    private String email;

    // Address
    private UserProfile.Address address;

    // Professional Information
    private List<String> gigPlatforms;
    private String primaryPlatform;
    private Integer yearsOfExperience;

    // Health Information (basic updates)
    private UserProfile.HealthMetrics healthMetrics;
}