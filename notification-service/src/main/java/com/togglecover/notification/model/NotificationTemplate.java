package com.togglecover.notification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notification_templates")
public class NotificationTemplate {
    @Id
    private String id;

    private String name;
    private String description;

    private String type; // EMAIL, SMS, PUSH, WHATSAPP
    private String category; // TOGGLE_ON, TOGGLE_OFF, CLAIM_SUBMITTED, PAYMENT_SUCCESS

    private Map<String, String> languages; // language -> template

    private String subject; // For email
    private String title; // For push notifications

    private Map<String, String> variables; // Template variables with descriptions

    private Boolean isActive;
    private Integer version;

    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}