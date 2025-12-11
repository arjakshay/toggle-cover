package com.togglecover.notification.service;

import com.google.firebase.messaging.*;
import com.togglecover.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PushNotificationService {

    private final FirebaseMessaging firebaseMessaging;
    private final UserDeviceService userDeviceService;

    public void sendPush(Notification notification) {
        try {
            // Get user's FCM tokens
            List<String> fcmTokens = userDeviceService.getUserFcmTokens(notification.getUserId());

            if (fcmTokens.isEmpty()) {
                log.warn("No FCM tokens found for user: {}", notification.getUserId());
                return;
            }

            // Create multicast message
            MulticastMessage message = MulticastMessage.builder()
                    .setNotification(com.google.firebase.messaging.Notification.builder()
                            .setTitle(notification.getTitle())
                            .setBody(notification.getMessage())
                            .build())
                    .putAllData(notification.getData() != null ?
                            notification.getData() : Map.of())
                    .addAllTokens(fcmTokens)
                    .setAndroidConfig(AndroidConfig.builder()
                            .setPriority(AndroidConfig.Priority.HIGH)
                            .setNotification(AndroidNotification.builder()
                                    .setChannelId("togglecover_alerts")
                                    .setSound("default")
                                    .setColor("#2563EB")
                                    .build())
                            .build())
                    .setApnsConfig(ApnsConfig.builder()
                            .setAps(Aps.builder()
                                    .setSound("default")
                                    .setBadge(1)
                                    .build())
                            .build())
                    .build();

            // Send to all devices
            BatchResponse response = firebaseMessaging.sendMulticast(message);

            log.info("Push notification sent to {} devices, {} successful",
                    fcmTokens.size(), response.getSuccessCount());

            if (response.getFailureCount() > 0) {
                List<SendResponse> responses = response.getResponses();
                for (int i = 0; i < responses.size(); i++) {
                    if (!responses.get(i).isSuccessful()) {
                        log.error("Failed to send to token {}: {}",
                                fcmTokens.get(i), responses.get(i).getException().getMessage());
                        // Remove invalid tokens
                        userDeviceService.removeFcmToken(notification.getUserId(), fcmTokens.get(i));
                    }
                }
            }

        } catch (FirebaseMessagingException e) {
            log.error("Failed to send push notification: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send push notification", e);
        }
    }

    public void sendToTopic(String topic, String title, String body, Map<String, String> data) {
        try {
            Message message = Message.builder()
                    .setTopic(topic)
                    .setNotification(com.google.firebase.messaging.Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    .putAllData(data)
                    .setAndroidConfig(AndroidConfig.builder()
                            .setPriority(AndroidConfig.Priority.HIGH)
                            .build())
                    .build();

            String response = firebaseMessaging.send(message);
            log.info("Successfully sent message to topic {}: {}", topic, response);

        } catch (FirebaseMessagingException e) {
            log.error("Failed to send message to topic {}: {}", topic, e.getMessage(), e);
        }
    }

    public void subscribeToTopic(List<String> fcmTokens, String topic) {
        try {
            TopicManagementResponse response = firebaseMessaging.subscribeToTopic(fcmTokens, topic);
            log.info("Subscribed {} tokens to topic {}, {} successful",
                    fcmTokens.size(), topic, response.getSuccessCount());
        } catch (FirebaseMessagingException e) {
            log.error("Failed to subscribe to topic {}: {}", topic, e.getMessage(), e);
        }
    }

    public void unsubscribeFromTopic(List<String> fcmTokens, String topic) {
        try {
            TopicManagementResponse response = firebaseMessaging.unsubscribeFromTopic(fcmTokens, topic);
            log.info("Unsubscribed {} tokens from topic {}, {} successful",
                    fcmTokens.size(), topic, response.getSuccessCount());
        } catch (FirebaseMessagingException e) {
            log.error("Failed to unsubscribe from topic {}: {}", topic, e.getMessage(), e);
        }
    }
}