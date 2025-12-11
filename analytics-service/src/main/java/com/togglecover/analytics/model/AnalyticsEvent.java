package com.togglecover.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "analytics_events")
public class AnalyticsEvent {
    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String eventType; // TOGGLE_ON, TOGGLE_OFF, CLAIM_FILED, PAYMENT, LOGIN, HEALTH_ACTIVITY

    private String sessionId;
    private String deviceId;
    private String platform; // ANDROID, IOS, WEB

    private Map<String, Object> properties;
    private Map<String, Object> context;

    @Indexed
    private LocalDateTime timestamp;

    private String ipAddress;
    private String userAgent;
    private String location;
    private Double latitude;
    private Double longitude;

    private LocalDateTime createdAt;
}