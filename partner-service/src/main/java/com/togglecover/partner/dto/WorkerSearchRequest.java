package com.togglecover.partner.dto;

import lombok.Data;
import com.togglecover.partner.model.WorkerManagement;

import java.time.LocalDate;

@Data
public class WorkerSearchRequest {

    private String zoneId;
    private String department;
    private WorkerManagement.WorkerStatus status;
    private String employmentType;
    private String searchText;

    private Integer minCoveragePercentage;
    private Integer minHealthScore;

    private Boolean hasActiveCoverage;
    private Boolean hasClaims;

    private LocalDate joiningDateFrom;
    private LocalDate joiningDateTo;

    private Integer page;
    private Integer size;
    private String sortBy;
    private String sortDirection;
}