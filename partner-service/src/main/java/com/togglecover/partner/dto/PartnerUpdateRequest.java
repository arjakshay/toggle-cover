package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

@Data
public class PartnerUpdateRequest {

    private String name;
    private String displayName;
    private String description;

    @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be 10 digits")
    private String phone;

    private String website;
    private String logoUrl;

    private AddressDTO address;
    private ContactPersonDTO contactPerson;
    private Map<String, Object> settings;
}