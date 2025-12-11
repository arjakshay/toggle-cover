package com.togglecover.notification.dto;

import lombok.Builder;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class NotificationRequest {

    @NotBlank(message = "User ID is required")
    private String userId;

    @NotBlank(message = "Notification type is required")
    private String type; // PUSH, SMS, EMAIL, WHATSAPP, IN_APP

    private String category; // TOGGLE, CLAIM, PAYMENT, HEALTH, PROMOTIONAL, ALERT

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Message is required")
    private String message;

    private String body;
    private Map<String, String> data;

    @NotNull(message = "Channels are required")
    private List<String> channels;

    private String senderId;
    private String partnerId;
    private String templateId;
    private Map<String, Object> templateVariables;
    private LocalDateTime scheduledAt;

    @Builder.Default
    private Integer priority = 1; // 1-5, 5 being highest
}