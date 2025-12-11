package com.togglecover.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtToken {
    private String token;
    private String userId;
    private String phone;
    private String role;
    private String tokenType; // ACCESS or REFRESH
    private Date issuedAt;
    private Date expiresAt;
    private Long expiresIn; // Time until expiration in milliseconds
}