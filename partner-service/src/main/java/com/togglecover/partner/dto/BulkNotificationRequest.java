package com.togglecover.partner.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class BulkNotificationRequest {

    @NotBlank(message = "Target is required")
    private String target; // ALL, ZONE, SELECTED

    private String zoneId;
    private List<String> workerIds;
    private List<String> departments;

    @NotBlank(message = "Message is required")
    private String message;

    private String title;
    private String category; // ANNOUNCEMENT, REMINDER, ALERT

    @NotNull(message = "Channels are required")
    private List<String> channels; // PUSH, SMS, EMAIL, IN_APP

    private String priority; // HIGH, MEDIUM, LOW
    private String actionUrl;
    private java.util.Map<String, Object> metadata;
}