package com.togglecover.user.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationService {

    public void sendToggleOnNotification(String userId) {
        log.info("Sending toggle ON notification to user: {}", userId);
        // In production, this would call the notification service
        // via REST API or messaging queue
    }

    public void sendToggleOffNotification(String userId) {
        log.info("Sending toggle OFF notification to user: {}", userId);
        // In production, this would call the notification service
    }

    public void sendHealthActivityNotification(String userId, String activityType, Integer points) {
        log.info("Sending health activity notification to user {}: {} ({} points)",
                userId, activityType, points);
    }

    public void sendLowHealthScoreNotification(String userId, Integer healthScore) {
        if (healthScore < 40) {
            log.info("Sending low health score alert to user {}: {}", userId, healthScore);
        }
    }
}