package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.Map;

@Data
public class PartnerRegistrationRequest {

    @NotBlank(message = "Company ID is required")
    @Pattern(regexp = "^[A-Z0-9_]+$", message = "Company ID must be uppercase with underscores")
    private String companyId;

    @NotBlank(message = "Company name is required")
    private String name;

    private String displayName;
    private String description;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be 10 digits")
    private String phone;

    private String website;
    private String logoUrl;

    private AddressDTO address;
    private ContactPersonDTO contactPerson;

    private String tier;
    private Map<String, Object> settings;

    private BigDecimal referralFeePercentage;
    private BigDecimal minimumGuarantee;
    private String paymentTerms;

    private String taxId;
    private String gstNumber;
}