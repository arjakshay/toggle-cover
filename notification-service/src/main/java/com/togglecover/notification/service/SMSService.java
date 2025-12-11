package com.togglecover.notification.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import com.togglecover.notification.model.Notification;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Slf4j
public class SMSService {

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.phone-number}")
    private String twilioPhoneNumber;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
    }

    public void sendSMS(Notification notification) {
        try {
            // Get user's phone number (would come from user service)
            String userPhone = getUserPhoneNumber(notification.getUserId());

            if (userPhone == null) {
                log.warn("No phone number found for user: {}", notification.getUserId());
                return;
            }

            String formattedPhone = formatPhoneNumber(userPhone);
            String messageBody = truncateForSMS(notification.getMessage());

            Message message = Message.creator(
                            new PhoneNumber(formattedPhone),
                            new PhoneNumber(twilioPhoneNumber),
                            messageBody)
                    .create();

            log.info("SMS sent to {}: {}, SID: {}",
                    formattedPhone, messageBody, message.getSid());

        } catch (Exception e) {
            log.error("Failed to send SMS: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send SMS", e);
        }
    }

    public void sendOTP(String phoneNumber, String otp) {
        try {
            String formattedPhone = formatPhoneNumber(phoneNumber);
            String message = String.format("Your ToggleCover OTP is: %s. Valid for 5 minutes.", otp);

            Message twilioMessage = Message.creator(
                            new PhoneNumber(formattedPhone),
                            new PhoneNumber(twilioPhoneNumber),
                            message)
                    .create();

            log.info("OTP SMS sent to {}: {}", formattedPhone, twilioMessage.getSid());

        } catch (Exception e) {
            log.error("Failed to send OTP SMS: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send OTP SMS", e);
        }
    }

    public void sendWhatsApp(Notification notification) {
        try {
            String userPhone = getUserPhoneNumber(notification.getUserId());
            String formattedPhone = "whatsapp:" + formatPhoneNumber(userPhone);
            String whatsappPhone = "whatsapp:" + twilioPhoneNumber;
            String messageBody = truncateForWhatsApp(notification.getMessage());

            Message message = Message.creator(
                            new PhoneNumber(formattedPhone),
                            new PhoneNumber(whatsappPhone),
                            messageBody)
                    .create();

            log.info("WhatsApp message sent to {}: {}, SID: {}",
                    formattedPhone, messageBody, message.getSid());

        } catch (Exception e) {
            log.error("Failed to send WhatsApp message: {}", e.getMessage(), e);
            // Fall back to SMS
            sendSMS(notification);
        }
    }

    private String getUserPhoneNumber(String userId) {
        // In production, call user service to get phone number
        // This is a simplified implementation
        return "+91" + "9876543210"; // Example
    }

    private String formatPhoneNumber(String phone) {
        if (phone.startsWith("+")) {
            return phone;
        }
        if (phone.startsWith("91")) {
            return "+" + phone;
        }
        if (phone.startsWith("0")) {
            return "+91" + phone.substring(1);
        }
        return "+91" + phone;
    }

    private String truncateForSMS(String message) {
        if (message.length() > 160) {
            return message.substring(0, 157) + "...";
        }
        return message;
    }

    private String truncateForWhatsApp(String message) {
        if (message.length() > 4096) {
            return message.substring(0, 4093) + "...";
        }
        return message;
    }

    public void sendBulkSMS(List<String> phoneNumbers, String message) {
        phoneNumbers.parallelStream().forEach(phone -> {
            try {
                sendSMS(Notification.builder()
                        .userId("BULK") // No specific user
                        .message(message)
                        .build());
            } catch (Exception e) {
                log.error("Failed to send bulk SMS to {}: {}", phone, e.getMessage());
            }
        });
    }
}