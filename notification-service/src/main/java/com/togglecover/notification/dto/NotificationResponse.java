package com.togglecover.notification.dto;

import com.togglecover.notification.model.Notification;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class NotificationResponse {
    private String notificationId;
    private String userId;
    private Notification.NotificationStatus status;
    private String message;
    private LocalDateTime sentAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime readAt;
    private Integer totalCount;
    private Integer successCount;
    private Integer failureCount;
}