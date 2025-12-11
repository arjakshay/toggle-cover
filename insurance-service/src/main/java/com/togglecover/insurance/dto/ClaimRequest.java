package com.togglecover.insurance.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ClaimRequest {
    @NotNull(message = "Claim type is required")
    private String claimType;

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    @NotNull(message = "Incident date is required")
    private LocalDate incidentDate;

    private String hospitalId;

    @NotNull(message = "Hospital name is required")
    private String hospitalName;

    @NotNull(message = "Diagnosis is required")
    private String diagnosis;

    private List<String> documentUrls;
}