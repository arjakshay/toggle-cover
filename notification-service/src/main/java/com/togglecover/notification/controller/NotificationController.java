package com.togglecover.notification.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.notification.dto.NotificationRequest;
import com.togglecover.notification.dto.NotificationResponse;
import com.togglecover.notification.model.Notification;
import com.togglecover.notification.service.NotificationService;
import com.togglecover.notification.service.SMSService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification management endpoints")
public class NotificationController {

    private final NotificationService notificationService;
    private final SMSService smsService;

    @Operation(summary = "Send notification")
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<NotificationResponse>> sendNotification(
            @Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.ok(ApiResponse.success("Notification sent", response));
    }

    @Operation(summary = "Send bulk notifications")
    @PostMapping("/send/bulk")
    public ResponseEntity<ApiResponse<NotificationResponse>> sendBulkNotification(
            @Valid @RequestBody List<NotificationRequest> requests) {
        NotificationResponse response = notificationService.sendBulkNotification(requests);
        return ResponseEntity.ok(ApiResponse.success("Bulk notifications queued", response));
    }

    @Operation(summary = "Send template notification")
    @PostMapping("/send/template/{templateName}")
    public ResponseEntity<ApiResponse<NotificationResponse>> sendTemplateNotification(
            @PathVariable String templateName,
            @RequestParam String userId,
            @RequestBody Map<String, Object> variables,
            @RequestParam List<String> channels) {
        NotificationResponse response = notificationService.sendTemplateNotification(
                templateName, userId, variables, channels);
        return ResponseEntity.ok(ApiResponse.success("Template notification sent", response));
    }

    @Operation(summary = "Get user notifications")
    @GetMapping("/user")
    public ResponseEntity<ApiResponse<List<Notification>>> getUserNotifications(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<Notification> notifications = notificationService.getUserNotifications(userId, page, size);
        return ResponseEntity.ok(ApiResponse.success(notifications));
    }

    @Operation(summary = "Mark notification as read")
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable String notificationId) {
        notificationService.markAsRead(notificationId);
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read", null));
    }

    @Operation(summary = "Mark all notifications as read")
    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            @RequestHeader("X-User-Id") String userId) {
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read", null));
    }

    @Operation(summary = "Send OTP (for testing)")
    @PostMapping("/otp/send")
    public ResponseEntity<ApiResponse<String>> sendOTP(
            @RequestParam String phoneNumber) {
        // Generate OTP
        String otp = String.format("%06d", (int) (Math.random() * 1000000));

        // Send via SMS
        smsService.sendOTP(phoneNumber, otp);

        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully"));
    }
}