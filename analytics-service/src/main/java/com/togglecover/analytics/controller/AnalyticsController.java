package com.togglecover.analytics.controller;

import com.togglecover.analytics.dto.AnalyticsResponse;
import com.togglecover.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Analytics and reporting endpoints")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @Operation(summary = "Get dashboard metrics")
    @GetMapping("/dashboard")
    public ResponseEntity<AnalyticsResponse> getDashboardMetrics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        AnalyticsResponse response = analyticsService.getDashboardMetrics(startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get user analytics")
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserAnalytics(@PathVariable String userId) {
        Map<String, Object> analytics = analyticsService.getUserAnalytics(userId);
        return ResponseEntity.ok(analytics);
    }

    @Operation(summary = "Get toggle analytics for date")
    @GetMapping("/toggles")
    public ResponseEntity<Map<String, Object>> getToggleAnalytics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Map<String, Object> analytics = analyticsService.getToggleAnalytics(date);
        return ResponseEntity.ok(analytics);
    }

    @Operation(summary = "Get anomaly detection results")
    @GetMapping("/anomalies")
    public ResponseEntity<Map<String, Object>> getAnomalies(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        // Return type should be List<Map<String, Object>> but simplified for now
        Map<String, Object> response = Map.of(
                "date", date,
                "anomalies", analyticsService.getAnomalyDetection(date)
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get predictive insights")
    @GetMapping("/predictions")
    public ResponseEntity<Map<String, Object>> getPredictiveInsights() {
        Map<String, Object> insights = analyticsService.getPredictiveInsights();
        return ResponseEntity.ok(insights);
    }

    @Operation(summary = "Get user retention metrics")
    @GetMapping("/retention")
    public ResponseEntity<Map<String, Object>> getUserRetention(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cohortDate,
            @RequestParam(defaultValue = "30") int days) {
        Map<String, Long> retention = analyticsService.getUserRetention(cohortDate, days);

        Map<String, Object> response = Map.of(
                "cohortDate", cohortDate,
                "cohortSize", retention.values().stream().findFirst().orElse(0L),
                "retentionByDay", retention
        );

        return ResponseEntity.ok(response);
    }
}