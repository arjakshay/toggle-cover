package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class AddWorkerRequest {

    @NotBlank(message = "Worker ID is required")
    private String workerId;

    private String userId; // Optional: link to existing user

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be 10 digits")
    private String phone;

    @Email(message = "Valid email is required")
    private String email;

    private String workerCode;
    private String department;
    private String designation;

    @NotBlank(message = "Employment type is required")
    private String employmentType; // FULL_TIME, PART_TIME, CONTRACT, GIG

    private LocalDate joiningDate;

    private WorkZoneDTO zone;
    private ShiftDetailsDTO shiftDetails;

    private List<String> tags;
    private Map<String, Object> metadata;
}