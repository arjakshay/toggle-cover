package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

@Data
public class WorkZoneDTO {

    @NotBlank(message = "Zone ID is required")
    private String zoneId;

    @NotBlank(message = "Zone name is required")
    private String zoneName;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "State is required")
    private String state;

    private List<Double> coordinates;
    private String supervisorId;
    private Integer workerCount;
}