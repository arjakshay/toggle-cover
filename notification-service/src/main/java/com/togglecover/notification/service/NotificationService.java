package com.togglecover.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.togglecover.notification.dto.NotificationRequest;
import com.togglecover.notification.dto.NotificationResponse;
import com.togglecover.notification.model.Notification;
import com.togglecover.notification.model.NotificationTemplate;
import com.togglecover.notification.repository.NotificationRepository;
import com.togglecover.notification.repository.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final EmailService emailService;
    private final SMSService smsService;
    private final PushNotificationService pushNotificationService;
    private final WhatsAppService whatsAppService;
    private final ObjectMapper objectMapper;

    @Transactional
    public NotificationResponse sendNotification(NotificationRequest request) {
        Notification notification = createNotificationFromRequest(request);
        notification = notificationRepository.save(notification);

        // Send through specified channels
        for (String channel : request.getChannels()) {
            try {
                sendThroughChannel(notification, channel);
                notification.setStatus(Notification.NotificationStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
            } catch (Exception e) {
                log.error("Failed to send notification through channel {}: {}",
                        channel, e.getMessage());
                notification.setStatus(Notification.NotificationStatus.FAILED);
                notification.setFailureReason(e.getMessage());
            }
        }

        notification.setUpdatedAt(LocalDateTime.now());
        notificationRepository.save(notification);

        return NotificationResponse.builder()
                .notificationId(notification.getId())
                .status(notification.getStatus())
                .message("Notification processing initiated")
                .build();
    }

    @Transactional
    public NotificationResponse sendBulkNotification(List<NotificationRequest> requests) {
        List<Notification> notifications = requests.stream()
                .map(this::createNotificationFromRequest)
                .collect(Collectors.toList());

        notificationRepository.saveAll(notifications);

        // Process notifications asynchronously
        notifications.forEach(this::processNotificationAsync);

        return NotificationResponse.builder()
                .message("Bulk notifications queued for processing")
                .totalCount(notifications.size())
                .build();
    }

    @Transactional
    public NotificationResponse sendTemplateNotification(String templateName,
                                                         String userId, Map<String, Object> variables, List<String> channels) {

        NotificationTemplate template = templateRepository.findByNameAndIsActiveTrue(templateName)
                .orElseThrow(() -> new RuntimeException("Template not found: " + templateName));

        String message = applyTemplate(template.getLanguages().get("en"), variables);
        String title = applyTemplate(template.getTitle(), variables);

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .type(template.getType())
                .category(template.getCategory())
                .title(title)
                .message(message)
                .channels(channels)
                .templateId(template.getId())
                .templateVariables(variables)
                .build();

        return sendNotification(request);
    }

    @KafkaListener(topics = "toggle-events", groupId = "notification-group")
    public void handleToggleEvent(String event) {
        try {
            Map<String, Object> eventData = objectMapper.readValue(event, Map.class);
            String userId = (String) eventData.get("userId");
            String action = (String) eventData.get("action");
            Double premium = (Double) eventData.get("premium");

            Map<String, Object> variables = Map.of(
                    "action", action,
                    "premium", premium,
                    "date", LocalDateTime.now().toLocalDate().toString()
            );

            if ("ON".equals(action)) {
                sendTemplateNotification("TOGGLE_ON", userId, variables,
                        List.of("PUSH", "SMS"));
            } else {
                sendTemplateNotification("TOGGLE_OFF", userId, variables,
                        List.of("PUSH"));
            }

            log.info("Processed toggle event for user: {}", userId);
        } catch (Exception e) {
            log.error("Error processing toggle event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "claim-events", groupId = "notification-group")
    public void handleClaimEvent(String event) {
        try {
            Map<String, Object> eventData = objectMapper.readValue(event, Map.class);
            String userId = (String) eventData.get("userId");
            String claimId = (String) eventData.get("claimId");
            String status = (String) eventData.get("status");

            Map<String, Object> variables = Map.of(
                    "claimId", claimId,
                    "status", status,
                    "date", LocalDateTime.now().toLocalDate().toString()
            );

            String templateName = "CLAIM_" + status.toUpperCase();
            sendTemplateNotification(templateName, userId, variables,
                    List.of("PUSH", "EMAIL"));

            log.info("Processed claim event for user: {}, claim: {}", userId, claimId);
        } catch (Exception e) {
            log.error("Error processing claim event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-group")
    public void handlePaymentEvent(String event) {
        try {
            Map<String, Object> eventData = objectMapper.readValue(event, Map.class);
            String userId = (String) eventData.get("userId");
            String status = (String) eventData.get("status");
            Double amount = (Double) eventData.get("amount");

            Map<String, Object> variables = Map.of(
                    "amount", amount,
                    "status", status,
                    "date", LocalDateTime.now().toLocalDate().toString()
            );

            String templateName = "PAYMENT_" + status.toUpperCase();
            sendTemplateNotification(templateName, userId, variables,
                    List.of("PUSH", "SMS", "WHATSAPP"));

            log.info("Processed payment event for user: {}, amount: {}", userId, amount);
        } catch (Exception e) {
            log.error("Error processing payment event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "weather-alerts", groupId = "notification-group")
    public void handleWeatherAlert(String event) {
        try {
            Map<String, Object> eventData = objectMapper.readValue(event, Map.class);
            List<String> userIds = (List<String>) eventData.get("userIds");
            String alertType = (String) eventData.get("alertType");
            String message = (String) eventData.get("message");

            for (String userId : userIds) {
                NotificationRequest request = NotificationRequest.builder()
                        .userId(userId)
                        .type("ALERT")
                        .category("WEATHER")
                        .title("Weather Alert")
                        .message(message)
                        .channels(List.of("PUSH", "SMS"))
                        .data(Map.of("alertType", alertType))
                        .build();

                sendNotification(request);
            }

            log.info("Sent weather alerts to {} users", userIds.size());
        } catch (Exception e) {
            log.error("Error processing weather alert: {}", e.getMessage(), e);
        }
    }

    public List<Notification> getUserNotifications(String userId, int page, int size) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .skip((long) page * size)
                .limit(size)
                .collect(Collectors.toList());
    }

    @Transactional
    public void markAsRead(String notificationId) {
        notificationRepository.findById(notificationId)
                .ifPresent(notification -> {
                    notification.setStatus(Notification.NotificationStatus.READ);
                    notification.setReadAt(LocalDateTime.now());
                    notification.setUpdatedAt(LocalDateTime.now());
                    notificationRepository.save(notification);
                });
    }

    @Transactional
    public void markAllAsRead(String userId) {
        List<Notification> notifications = notificationRepository
                .findByUserIdAndStatus(userId, Notification.NotificationStatus.DELIVERED);

        notifications.forEach(notification -> {
            notification.setStatus(Notification.NotificationStatus.READ);
            notification.setReadAt(LocalDateTime.now());
            notification.setUpdatedAt(LocalDateTime.now());
        });

        notificationRepository.saveAll(notifications);
    }

    private Notification createNotificationFromRequest(NotificationRequest request) {
        return Notification.builder()
                .id(UUID.randomUUID().toString())
                .userId(request.getUserId())
                .type(request.getType())
                .category(request.getCategory())
                .title(request.getTitle())
                .message(request.getMessage())
                .body(request.getBody())
                .data(request.getData())
                .channels(request.getChannels())
                .status(Notification.NotificationStatus.PENDING)
                .retryCount(0)
                .senderId(request.getSenderId())
                .partnerId(request.getPartnerId())
                .templateId(request.getTemplateId())
                .templateVariables(request.getTemplateVariables())
                .scheduledAt(request.getScheduledAt())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private void sendThroughChannel(Notification notification, String channel) {
        switch (channel.toUpperCase()) {
            case "EMAIL":
                emailService.sendEmail(notification);
                break;
            case "SMS":
                smsService.sendSMS(notification);
                break;
            case "PUSH":
                pushNotificationService.sendPush(notification);
                break;
            case "WHATSAPP":
                whatsAppService.sendWhatsApp(notification);
                break;
            case "IN_APP":
                // Store in database for in-app notifications
                break;
            default:
                throw new IllegalArgumentException("Unsupported channel: " + channel);
        }
    }

    private void processNotificationAsync(Notification notification) {
        // Implement async processing using @Async or messaging queue
        // This would handle retries, batching, etc.
    }

    private String applyTemplate(String template, Map<String, Object> variables) {
        String result = template;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            result = result.replace(placeholder,
                    entry.getValue() != null ? entry.getValue().toString() : "");
        }
        return result;
    }
}