package com.togglecover.analytics.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.togglecover.analytics.dto.AnalyticsResponse;
import com.togglecover.analytics.model.AnalyticsEvent;
import com.togglecover.analytics.model.DashboardMetrics;
import com.togglecover.analytics.repository.AnalyticsEventRepository;
import com.togglecover.analytics.repository.DashboardMetricsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final AnalyticsEventRepository eventRepository;
    private final DashboardMetricsRepository metricsRepository;
    private final SparkService sparkService;
    private final ObjectMapper objectMapper;

    @Transactional
    public void trackEvent(AnalyticsEvent event) {
        event.setCreatedAt(LocalDateTime.now());
        eventRepository.save(event);

        log.info("Tracked event: {} for user: {}", event.getEventType(), event.getUserId());
    }

    @KafkaListener(topics = "analytics-events", groupId = "analytics-group")
    public void processAnalyticsEvent(String event) {
        try {
            Map<String, Object> eventData = objectMapper.readValue(event, Map.class);

            AnalyticsEvent analyticsEvent = AnalyticsEvent.builder()
                    .userId((String) eventData.get("userId"))
                    .eventType((String) eventData.get("eventType"))
                    .sessionId((String) eventData.get("sessionId"))
                    .deviceId((String) eventData.get("deviceId"))
                    .platform((String) eventData.get("platform"))
                    .properties((Map<String, Object>) eventData.get("properties"))
                    .context((Map<String, Object>) eventData.get("context"))
                    .timestamp(LocalDateTime.parse((String) eventData.get("timestamp")))
                    .ipAddress((String) eventData.get("ipAddress"))
                    .userAgent((String) eventData.get("userAgent"))
                    .location((String) eventData.get("location"))
                    .latitude(eventData.get("latitude") != null ?
                            Double.parseDouble(eventData.get("latitude").toString()) : null)
                    .longitude(eventData.get("longitude") != null ?
                            Double.parseDouble(eventData.get("longitude").toString()) : null)
                    .build();

            trackEvent(analyticsEvent);

        } catch (Exception e) {
            log.error("Error processing analytics event: {}", e.getMessage(), e);
        }
    }

    @Scheduled(cron = "0 0 * * * *") // Every hour
    public void calculateHourlyMetrics() {
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(1);

        DashboardMetrics metrics = calculateMetrics(startTime, endTime, "HOURLY");
        metrics.setDate(LocalDate.now());
        metricsRepository.save(metrics);

        log.info("Calculated hourly metrics for period: {} to {}", startTime, endTime);
    }

    @Scheduled(cron = "0 0 0 * * *") // Daily at midnight
    public void calculateDailyMetrics() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        Dataset<Row> events = sparkService.loadEventsForDate(yesterday);
        DashboardMetrics metrics = sparkService.calculateDailyMetrics(events, yesterday);
        metricsRepository.save(metrics);

        log.info("Calculated daily metrics for date: {}", yesterday);
    }

    @Scheduled(cron = "0 0 0 * * MON") // Weekly on Monday
    public void calculateWeeklyMetrics() {
        LocalDate lastWeekStart = LocalDate.now().minusWeeks(1).with(java.time.DayOfWeek.MONDAY);
        LocalDate lastWeekEnd = lastWeekStart.plusDays(6);

        Dataset<Row> events = sparkService.loadEventsForPeriod(lastWeekStart, lastWeekEnd);
        DashboardMetrics metrics = sparkService.calculateWeeklyMetrics(events, lastWeekStart);
        metricsRepository.save(metrics);

        log.info("Calculated weekly metrics for period: {} to {}", lastWeekStart, lastWeekEnd);
    }

    @Scheduled(cron = "0 0 0 1 * *") // Monthly on 1st
    public void calculateMonthlyMetrics() {
        LocalDate lastMonth = LocalDate.now().minusMonths(1);
        LocalDate monthStart = lastMonth.withDayOfMonth(1);
        LocalDate monthEnd = lastMonth.withDayOfMonth(lastMonth.lengthOfMonth());

        Dataset<Row> events = sparkService.loadEventsForPeriod(monthStart, monthEnd);
        DashboardMetrics metrics = sparkService.calculateMonthlyMetrics(events, monthStart);
        metricsRepository.save(metrics);

        log.info("Calculated monthly metrics for period: {} to {}", monthStart, monthEnd);
    }

    public AnalyticsResponse getDashboardMetrics(LocalDate startDate, LocalDate endDate) {
        List<DashboardMetrics> metrics = metricsRepository.findByDateBetween(startDate, endDate);

        int totalUsers = metrics.stream().mapToInt(DashboardMetrics::getTotalUsers).sum();
        int activeUsers = metrics.stream().mapToInt(DashboardMetrics::getActiveUsers).sum();
        BigDecimal totalPremium = metrics.stream()
                .map(DashboardMetrics::getTotalPremiumCollected)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalClaims = metrics.stream()
                .map(DashboardMetrics::getTotalClaimsPaid)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal claimsRatio = totalPremium.compareTo(BigDecimal.ZERO) > 0 ?
                totalClaims.divide(totalPremium, 4, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO;

        return AnalyticsResponse.builder()
                .periodStart(startDate)
                .periodEnd(endDate)
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .newUsers(metrics.stream().mapToInt(DashboardMetrics::getNewUsers).sum())
                .churnedUsers(metrics.stream().mapToInt(DashboardMetrics::getChurnedUsers).sum())
                .totalToggles(metrics.stream().mapToInt(DashboardMetrics::getTotalToggles).sum())
                .activeToggles(metrics.stream().mapToInt(DashboardMetrics::getActiveToggles).sum())
                .toggleActivationRate(metrics.stream()
                        .mapToDouble(DashboardMetrics::getToggleActivationRate)
                        .average()
                        .orElse(0.0))
                .totalPremiumCollected(totalPremium)
                .totalClaimsPaid(totalClaims)
                .claimsRatio(claimsRatio)
                .averageHealthScore(metrics.stream()
                        .mapToDouble(DashboardMetrics::getAverageHealthScore)
                        .average()
                        .orElse(0.0))
                .totalHealthPoints(metrics.stream()
                        .mapToInt(DashboardMetrics::getTotalHealthPoints)
                        .sum())
                .highRiskUsers(metrics.stream()
                        .mapToInt(DashboardMetrics::getHighRiskUsers)
                        .sum())
                .anomalyCount(metrics.stream()
                        .mapToInt(DashboardMetrics::getAnomalyCount)
                        .sum())
                .build();
    }

    public Map<String, Object> getUserAnalytics(String userId) {
        List<AnalyticsEvent> userEvents = eventRepository.findByUserId(userId);

        Map<String, Long> eventCounts = userEvents.stream()
                .collect(Collectors.groupingBy(AnalyticsEvent::getEventType, Collectors.counting()));

        long totalSessions = userEvents.stream()
                .map(AnalyticsEvent::getSessionId)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        LocalDateTime firstEvent = userEvents.stream()
                .map(AnalyticsEvent::getTimestamp)
                .min(LocalDateTime::compareTo)
                .orElse(null);

        LocalDateTime lastEvent = userEvents.stream()
                .map(AnalyticsEvent::getTimestamp)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        // Calculate toggle statistics
        long toggleOnCount = userEvents.stream()
                .filter(e -> "TOGGLE_ON".equals(e.getEventType()))
                .count();
        long toggleOffCount = userEvents.stream()
                .filter(e -> "TOGGLE_OFF".equals(e.getEventType()))
                .count();
        double toggleActivationRate = (toggleOnCount + toggleOffCount) > 0 ?
                (double) toggleOnCount / (toggleOnCount + toggleOffCount) : 0.0;

        // Platform distribution
        Map<String, Long> platformDistribution = userEvents.stream()
                .filter(e -> e.getPlatform() != null)
                .collect(Collectors.groupingBy(AnalyticsEvent::getPlatform, Collectors.counting()));

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("totalEvents", userEvents.size());
        result.put("totalSessions", totalSessions);
        result.put("firstEvent", firstEvent);
        result.put("lastEvent", lastEvent);
        result.put("eventCounts", eventCounts);
        result.put("platformDistribution", platformDistribution);
        result.put("toggleOnCount", toggleOnCount);
        result.put("toggleOffCount", toggleOffCount);
        result.put("toggleActivationRate", toggleActivationRate);
        result.put("uniquePlatforms", userEvents.stream()
                .map(AnalyticsEvent::getPlatform)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList()));

        return result;
    }

    public Map<String, Object> getToggleAnalytics(LocalDate date) {
        List<AnalyticsEvent> toggleEvents = eventRepository.findByEventTypeAndDate(
                Arrays.asList("TOGGLE_ON", "TOGGLE_OFF"), date);

        Map<String, Long> toggleCounts = toggleEvents.stream()
                .collect(Collectors.groupingBy(AnalyticsEvent::getEventType, Collectors.counting()));

        // Toggles by hour
        Map<Integer, Long> togglesByHour = toggleEvents.stream()
                .collect(Collectors.groupingBy(
                        event -> event.getTimestamp().getHour(),
                        Collectors.counting()));

        // Toggles by location
        Map<String, Long> togglesByLocation = toggleEvents.stream()
                .filter(e -> e.getLocation() != null)
                .collect(Collectors.groupingBy(
                        AnalyticsEvent::getLocation,
                        Collectors.counting()));

        // Platform distribution
        Map<String, Long> togglesByPlatform = toggleEvents.stream()
                .filter(e -> e.getPlatform() != null)
                .collect(Collectors.groupingBy(
                        AnalyticsEvent::getPlatform,
                        Collectors.counting()));

        Map<String, Object> result = new HashMap<>();
        result.put("date", date);
        result.put("totalToggles", toggleEvents.size());
        result.put("toggleCounts", toggleCounts);
        result.put("togglesByHour", togglesByHour);
        result.put("togglesByLocation", togglesByLocation);
        result.put("togglesByPlatform", togglesByPlatform);
        result.put("uniqueUsers", toggleEvents.stream()
                .map(AnalyticsEvent::getUserId)
                .distinct()
                .count());

        long toggleOnCount = toggleCounts.getOrDefault("TOGGLE_ON", 0L);
        long toggleOffCount = toggleCounts.getOrDefault("TOGGLE_OFF", 0L);
        double activationRate = (toggleOnCount + toggleOffCount) > 0 ?
                (double) toggleOnCount / (toggleOnCount + toggleOffCount) : 0.0;
        result.put("activationRate", activationRate);

        return result;
    }

    public List<Map<String, Object>> getAnomalyDetection(LocalDate date) {
        Dataset<Row> events = sparkService.loadEventsForDate(date);
        return sparkService.detectAnomalies(events);
    }

    public Map<String, Object> getPredictiveInsights() {
        Dataset<Row> historicalData = sparkService.loadHistoricalData();
        return sparkService.generatePredictions(historicalData);
    }

    public Map<String, Long> getUserRetention(LocalDate cohortDate, int days) {
        // This method should be implemented in SparkService
        // For now, returning mock data
        Map<String, Long> retention = new HashMap<>();
        for (int day = 1; day <= days; day++) {
            retention.put("day_" + day, 100L - (day * 5L));
        }
        return retention;
    }

    private DashboardMetrics calculateMetrics(LocalDateTime startTime, LocalDateTime endTime, String period) {
        List<AnalyticsEvent> events = eventRepository.findByTimestampBetween(startTime, endTime);

        Set<String> uniqueUsers = events.stream()
                .map(AnalyticsEvent::getUserId)
                .collect(Collectors.toSet());

        long toggleOnEvents = events.stream()
                .filter(e -> "TOGGLE_ON".equals(e.getEventType()))
                .count();

        long toggleOffEvents = events.stream()
                .filter(e -> "TOGGLE_OFF".equals(e.getEventType()))
                .count();

        // Toggles by hour
        Map<String, Integer> toggleByHour = events.stream()
                .filter(e -> "TOGGLE_ON".equals(e.getEventType()) || "TOGGLE_OFF".equals(e.getEventType()))
                .collect(Collectors.groupingBy(
                        e -> String.format("%02d:00", e.getTimestamp().getHour()),
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)
                ));

        return DashboardMetrics.builder()
                .date(LocalDate.from(startTime))
                .period(period)
                .totalUsers(uniqueUsers.size())
                .activeUsers(uniqueUsers.size())
                .totalToggles((int) (toggleOnEvents + toggleOffEvents))
                .activeToggles((int) toggleOnEvents)
                .toggleActivationRate(toggleOnEvents > 0 ?
                        (double) toggleOnEvents / (toggleOnEvents + toggleOffEvents) : 0.0)
                .toggleByHour(toggleByHour)
                .calculatedAt(LocalDateTime.now())
                .build();
    }
}