package com.togglecover.notification.service;

import com.togglecover.notification.model.Notification;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Properties;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${notification.email.templates.enabled:true}")
    private boolean emailTemplatesEnabled;

    @Transactional
    public void sendEmail(Notification notification) {
        if (!emailTemplatesEnabled) {
            log.info("Email notifications are disabled. Skipping email for notification: {}",
                    notification.getId());
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(getUserEmail(notification.getUserId())); // Would fetch from user service
            helper.setSubject(notification.getTitle());
            helper.setText(buildEmailBody(notification), true); // HTML content

            mailSender.send(message);

            log.info("Email sent for notification: {} to user: {}",
                    notification.getId(), notification.getUserId());

        } catch (MessagingException e) {
            log.error("Failed to send email for notification {}: {}",
                    notification.getId(), e.getMessage());
            throw new RuntimeException("Email sending failed", e);
        }
    }

    @Transactional
    public void sendBulkEmail(List<Notification> notifications) {
        for (Notification notification : notifications) {
            try {
                sendEmail(notification);
            } catch (Exception e) {
                log.error("Failed to send bulk email for notification {}: {}",
                        notification.getId(), e.getMessage());
                // Continue with other notifications
            }
        }
    }

    public void sendEmailWithTemplate(String toEmail, String templateName,
                                      java.util.Map<String, Object> variables) {
        // Implement template-based email sending
        // Would fetch template from database and apply variables
        log.info("Sending template email '{}' to: {}", templateName, toEmail);
    }

    private String getUserEmail(String userId) {
        // In production, fetch from user service
        // For now, return a mock email
        return userId + "@example.com";
    }

    private String buildEmailBody(Notification notification) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html>");
        html.append("<head>");
        html.append("<meta charset=\"UTF-8\">");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; line-height: 1.6; }");
        html.append(".container { max-width: 600px; margin: 0 auto; padding: 20px; }");
        html.append(".header { background-color: #4CAF50; color: white; padding: 20px; text-align: center; }");
        html.append(".content { padding: 20px; background-color: #f9f9f9; }");
        html.append(".footer { text-align: center; padding: 20px; color: #666; font-size: 12px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        html.append("<div class=\"container\">");
        html.append("<div class=\"header\">");
        html.append("<h1>ToggleCover</h1>");
        html.append("</div>");
        html.append("<div class=\"content\">");
        html.append("<h2>").append(notification.getTitle()).append("</h2>");
        html.append("<p>").append(notification.getMessage()).append("</p>");

        if (notification.getBody() != null) {
            html.append("<div>").append(notification.getBody()).append("</div>");
        }

        if (notification.getData() != null && !notification.getData().isEmpty()) {
            html.append("<hr>");
            html.append("<h3>Additional Information</h3>");
            html.append("<ul>");
            notification.getData().forEach((key, value) ->
                    html.append("<li><strong>").append(key).append(":</strong> ").append(value).append("</li>")
            );
            html.append("</ul>");
        }

        html.append("</div>");
        html.append("<div class=\"footer\">");
        html.append("<p>This is an automated message from ToggleCover. Please do not reply.</p>");
        html.append("<p>© ").append(java.time.LocalDate.now().getYear()).append(" ToggleCover. All rights reserved.</p>");
        html.append("</div>");
        html.append("</div>");
        html.append("</body>");
        html.append("</html>");

        return html.toString();
    }

    // Add JavaMailSender configuration in your main application
    @Configuration
    public static class EmailConfig {
        @Bean
        public JavaMailSender javaMailSender(
                @Value("${spring.mail.host}") String host,
                @Value("${spring.mail.port}") int port,
                @Value("${spring.mail.username}") String username,
                @Value("${spring.mail.password}") String password) {

            JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
            mailSender.setHost(host);
            mailSender.setPort(port);
            mailSender.setUsername(username);
            mailSender.setPassword(password);

            Properties props = mailSender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.debug", "true");

            return mailSender;
        }
    }
}