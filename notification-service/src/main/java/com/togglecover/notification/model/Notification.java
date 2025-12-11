package com.togglecover.notification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;

    @Indexed
    private String userId;

    private String type; // PUSH, SMS, EMAIL, WHATSAPP, IN_APP
    private String category; // TOGGLE, CLAIM, PAYMENT, HEALTH, PROMOTIONAL, ALERT

    private String title;
    private String message;
    private String body;

    private Map<String, String> data; // Additional data for deep linking

    private List<String> channels; // Channels to send through

    @Builder.Default
    private NotificationStatus status = NotificationStatus.PENDING;

    private Integer retryCount;
    private String failureReason;

    private LocalDateTime scheduledAt;
    private LocalDateTime sentAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime readAt;

    private String senderId; // For partner notifications
    private String partnerId;

    private String templateId; // For template-based notifications
    private Map<String, Object> templateVariables;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum NotificationStatus {
        PENDING, SENT, DELIVERED, FAILED, READ, SCHEDULED
    }
}