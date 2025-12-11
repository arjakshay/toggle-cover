package com.togglecover.partner.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ShiftDetailsDTO {

    private String shiftId;
    private String shiftType; // MORNING, EVENING, NIGHT, FLEXI

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private Integer workingDays; // Bitmask: 1=Mon, 2=Tue, 4=Wed, etc.

    private Boolean isAutoToggleEnabled;
    private LocalDateTime autoToggleStart;
    private LocalDateTime autoToggleEnd;
}