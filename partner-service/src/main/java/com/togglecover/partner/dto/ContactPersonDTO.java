package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Data
public class ContactPersonDTO {

    @NotBlank(message = "Contact person name is required")
    private String name;

    private String designation;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Valid email is required")
    private String email;

    @NotBlank(message = "Contact phone is required")
    private String phone;

    private String department;
}