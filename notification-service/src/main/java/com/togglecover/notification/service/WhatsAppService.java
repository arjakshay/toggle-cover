package com.togglecover.notification.service;

import com.togglecover.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WhatsAppService {

    private final RestTemplate restTemplate;

    @Value("${whatsapp.api.url:https://graph.facebook.com/v18.0}")
    private String whatsappApiUrl;

    @Value("${whatsapp.api.token}")
    private String whatsappApiToken;

    @Value("${whatsapp.phone.number.id}")
    private String phoneNumberId;

    @Value("${notification.whatsapp.enabled:false}")
    private boolean whatsappEnabled;

    @Transactional
    public void sendWhatsApp(Notification notification) {
        if (!whatsappEnabled) {
            log.info("WhatsApp notifications are disabled. Skipping WhatsApp for notification: {}",
                    notification.getId());
            return;
        }

        try {
            String phoneNumber = getUserPhoneNumber(notification.getUserId());
            if (phoneNumber == null || phoneNumber.isEmpty()) {
                log.warn("No phone number found for user: {}", notification.getUserId());
                return;
            }

            // Format phone number (remove + and any spaces)
            String formattedPhone = phoneNumber.replace("+", "").replace(" ", "");

            Map<String, Object> requestBody = new HashMap<>();
            Map<String, String> messagingProduct = new HashMap<>();
            messagingProduct.put("messaging_product", "whatsapp");
            requestBody.putAll(messagingProduct);

            Map<String, String> recipient = new HashMap<>();
            recipient.put("phone_number", formattedPhone);
            requestBody.put("to", recipient.get("phone_number"));

            Map<String, Object> message = new HashMap<>();
            Map<String, String> text = new HashMap<>();
            text.put("preview_url", "false");
            text.put("body", notification.getMessage());
            message.put("text", text);
            requestBody.put("text", text);

            // Add template if available
            if (notification.getTemplateId() != null) {
                Map<String, Object> template = buildTemplateMessage(notification);
                requestBody.put("template", template);
            } else {
                requestBody.put("type", "text");
                requestBody.put("text", text);
            }

            String url = whatsappApiUrl + "/" + phoneNumberId + "/messages";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(whatsappApiToken);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                log.info("WhatsApp message sent for notification: {} to user: {}",
                        notification.getId(), notification.getUserId());
            } else {
                log.error("Failed to send WhatsApp message for notification {}: {}",
                        notification.getId(), response.getBody());
                throw new RuntimeException("WhatsApp sending failed");
            }

        } catch (Exception e) {
            log.error("Failed to send WhatsApp for notification {}: {}",
                    notification.getId(), e.getMessage());
            throw new RuntimeException("WhatsApp sending failed", e);
        }
    }

    @Transactional
    public void sendWhatsAppTemplate(String phoneNumber, String templateName,
                                     java.util.Map<String, Object> variables) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("messaging_product", "whatsapp");
            requestBody.put("to", phoneNumber.replace("+", "").replace(" ", ""));

            Map<String, Object> template = new HashMap<>();
            template.put("name", templateName);

            // Add language
            Map<String, String> language = new HashMap<>();
            language.put("code", "en");
            template.put("language", language);

            // Add components if variables exist
            if (variables != null && !variables.isEmpty()) {
                Map<String, Object>[] components = new Map[1];
                Map<String, Object> bodyComponent = new HashMap<>();
                bodyComponent.put("type", "body");

                Map<String, String>[] parameters = new Map[variables.size()];
                int i = 0;
                for (Map.Entry<String, Object> entry : variables.entrySet()) {
                    Map<String, String> param = new HashMap<>();
                    param.put("type", "text");
                    param.put("text", entry.getValue().toString());
                    parameters[i++] = param;
                }
                bodyComponent.put("parameters", parameters);
                components[0] = bodyComponent;
                template.put("components", components);
            }

            requestBody.put("type", "template");
            requestBody.put("template", template);

            String url = whatsappApiUrl + "/" + phoneNumberId + "/messages";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(whatsappApiToken);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            restTemplate.postForEntity(url, request, Map.class);

            log.info("WhatsApp template '{}' sent to: {}", templateName, phoneNumber);

        } catch (Exception e) {
            log.error("Failed to send WhatsApp template '{}': {}", templateName, e.getMessage());
            throw new RuntimeException("WhatsApp template sending failed", e);
        }
    }

    private String getUserPhoneNumber(String userId) {
        // In production, fetch from user service
        // For now, return a mock phone number
        return "+919876543210"; // Example Indian number
    }

    private Map<String, Object> buildTemplateMessage(Notification notification) {
        Map<String, Object> template = new HashMap<>();
        template.put("name", notification.getTemplateId());

        Map<String, String> language = new HashMap<>();
        language.put("code", "en");
        template.put("language", language);

        if (notification.getTemplateVariables() != null &&
                !notification.getTemplateVariables().isEmpty()) {

            Map<String, Object>[] components = new Map[1];
            Map<String, Object> bodyComponent = new HashMap<>();
            bodyComponent.put("type", "body");

            Map<String, String>[] parameters = new Map[notification.getTemplateVariables().size()];
            int i = 0;
            for (Map.Entry<String, Object> entry : notification.getTemplateVariables().entrySet()) {
                Map<String, String> param = new HashMap<>();
                param.put("type", "text");
                param.put("text", entry.getValue() != null ? entry.getValue().toString() : "");
                parameters[i++] = param;
            }
            bodyComponent.put("parameters", parameters);
            components[0] = bodyComponent;
            template.put("components", components);
        }

        return template;
    }
}