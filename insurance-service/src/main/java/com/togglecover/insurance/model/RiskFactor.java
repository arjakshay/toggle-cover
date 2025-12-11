package com.togglecover.insurance.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskFactor {
    private BigDecimal multiplier;
    private String reason;
    private Map<String, Object> data;

    // Risk categories
    public enum RiskCategory {
        WEATHER, LOCATION, HEALTH, TIME, BEHAVIOR
    }
}