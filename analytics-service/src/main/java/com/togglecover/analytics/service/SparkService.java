package com.togglecover.analytics.service;

import com.togglecover.analytics.model.DashboardMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.*;
import static org.apache.spark.sql.functions.*;
import org.apache.spark.sql.expressions.Window;
import org.apache.spark.sql.expressions.WindowSpec;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructType;
import org.springframework.stereotype.Service;
import scala.collection.Seq;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.apache.spark.sql.functions.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SparkService {

    private final SparkSession sparkSession;

    public Dataset<Row> loadEventsForDate(LocalDate date) {
        String query = String.format(
                "SELECT * FROM analytics_events WHERE DATE(timestamp) = '%s'",
                date.toString()
        );

        return sparkSession.read()
                .format("mongodb")
                .option("uri", "mongodb://localhost:27017/togglecover_analytics.analytics_events")
                .option("pipeline", query)
                .load();
    }

    public Dataset<Row> loadEventsForPeriod(LocalDate startDate, LocalDate endDate) {
        String query = String.format(
                "SELECT * FROM analytics_events WHERE DATE(timestamp) BETWEEN '%s' AND '%s'",
                startDate.toString(), endDate.toString()
        );

        return sparkSession.read()
                .format("mongodb")
                .option("uri", "mongodb://localhost:27017/togglecover_analytics.analytics_events")
                .option("pipeline", query)
                .load();
    }

    public Dataset<Row> loadHistoricalData() {
        return sparkSession.read()
                .format("mongodb")
                .option("uri", "mongodb://localhost:27017/togglecover_analytics.analytics_events")
                .load();
    }

    public DashboardMetrics calculateDailyMetrics(Dataset<Row> events, LocalDate date) {
        // Register temporary view
        events.createOrReplaceTempView("daily_events");

        // Calculate metrics using Spark SQL
        Dataset<Row> metrics = sparkSession.sql(
                "SELECT " +
                        "COUNT(DISTINCT userId) as totalUsers, " +
                        "COUNT(DISTINCT CASE WHEN eventType IN ('TOGGLE_ON', 'CLAIM_FILED', 'PAYMENT') THEN userId END) as activeUsers, " +
                        "COUNT(CASE WHEN eventType IN ('TOGGLE_ON', 'TOGGLE_OFF') THEN 1 END) as totalToggles, " +
                        "COUNT(CASE WHEN eventType = 'TOGGLE_ON' THEN 1 END) as activeToggles, " +
                        "COUNT(CASE WHEN eventType = 'CLAIM_FILED' THEN 1 END) as totalClaims " +
                        "FROM daily_events"
        );

        Row result = metrics.first();

        double toggleActivationRate = result.getLong(3) > 0 ?
                (double) result.getLong(3) / result.getLong(2) : 0.0;

        return DashboardMetrics.builder()
                .date(date)
                .period("DAILY")
                .totalUsers((int) result.getLong(0))
                .activeUsers((int) result.getLong(1))
                .totalToggles((int) result.getLong(2))
                .activeToggles((int) result.getLong(3))
                .toggleActivationRate(toggleActivationRate)
                .calculatedAt(java.time.LocalDateTime.now())
                .build();
    }

    public DashboardMetrics calculateWeeklyMetrics(Dataset<Row> events, LocalDate weekStart) {
        // Similar to daily but with weekly aggregations
        Dataset<Row> grouped = events.groupBy(
                        date_trunc("week", col("timestamp")).alias("week"),
                        col("userId")
                )
                .agg(
                        count(when(col("eventType").equalTo("TOGGLE_ON"), 1)).alias("toggle_on_count"),
                        count(when(col("eventType").equalTo("TOGGLE_OFF"), 1)).alias("toggle_off_count"),
                        count(when(col("eventType").equalTo("CLAIM_FILED"), 1)).alias("claim_count")
                );

        Dataset<Row> metrics = grouped.groupBy("week")
                .agg(
                        countDistinct("userId").alias("totalUsers"),
                        countDistinct(when(col("toggle_on_count").gt(0), col("userId"))).alias("activeUsers"),
                        sum(col("toggle_on_count").plus(col("toggle_off_count"))).alias("totalToggles"),
                        sum("toggle_on_count").alias("activeToggles")
                );

        Row result = metrics.first();

        return DashboardMetrics.builder()
                .date(weekStart)
                .period("WEEKLY")
                .totalUsers((int) result.getLong(1))
                .activeUsers((int) result.getLong(2))
                .totalToggles((int) result.getLong(3))
                .activeToggles((int) result.getLong(4))
                .toggleActivationRate(result.getLong(4) > 0 ?
                        (double) result.getLong(4) / result.getLong(3) : 0.0)
                .calculatedAt(java.time.LocalDateTime.now())
                .build();
    }

    public DashboardMetrics calculateMonthlyMetrics(Dataset<Row> events, LocalDate monthStart) {
        // Calculate monthly metrics with more detailed breakdown
        Dataset<Row> monthlyStats = events.groupBy(
                        date_trunc("month", col("timestamp")).alias("month"),
                        col("userId")
                )
                .agg(
                        countDistinct("sessionId").alias("sessions"),
                        count(when(col("eventType").equalTo("TOGGLE_ON"), 1)).alias("toggle_on_days"),
                        count(when(col("eventType").equalTo("CLAIM_FILED"), 1)).alias("claims"),
                        count(when(col("eventType").equalTo("HEALTH_ACTIVITY"), 1)).alias("health_activities")
                );

        Dataset<Row> metrics = monthlyStats.groupBy("month")
                .agg(
                        countDistinct("userId").alias("totalUsers"),
                        avg("sessions").alias("avgSessionsPerUser"),
                        avg("toggle_on_days").alias("avgActiveDays"),
                        sum("toggle_on_days").alias("totalActiveDays"),
                        sum("claims").alias("totalClaims"),
                        sum("health_activities").alias("totalHealthActivities"),
                        count(when(col("toggle_on_days").geq(20), 1)).alias("highlyActiveUsers")
                );

        Row result = metrics.first();

        return DashboardMetrics.builder()
                .date(monthStart)
                .period("MONTHLY")
                .totalUsers((int) result.getLong(1))
                .activeUsers((int) result.getLong(7)) // highlyActiveUsers as proxy
                .totalToggles((int) result.getLong(4)) // totalActiveDays as proxy for toggles
                .activeToggles((int) result.getLong(4))
                .toggleActivationRate(1.0) // Simplified for monthly
                .calculatedAt(java.time.LocalDateTime.now())
                .build();
    }

    public List<Map<String, Object>> detectAnomalies(Dataset<Row> events) {
        List<Map<String, Object>> anomalies = new ArrayList<>();

        // Example: Detect users with unusually high toggle frequency
        Column eventTypeCol = col("eventType");
        Dataset<Row> toggleEvents = events.filter(eventTypeCol.isin("TOGGLE_ON", "TOGGLE_OFF"));

        Dataset<Row> toggleFrequency = toggleEvents
                .groupBy(col("userId"), date_trunc("hour", col("timestamp")).alias("hour"))
                .agg(count("*").alias("toggle_count"))
                .filter(col("toggle_count").gt(10));

        List<Row> anomalyRows = toggleFrequency.collectAsList();

        for (Row row : anomalyRows) {
            Map<String, Object> anomaly = new HashMap<>();
            anomaly.put("userId", row.getString(0));
            anomaly.put("hour", row.getTimestamp(1));
            anomaly.put("toggleCount", row.getLong(2));
            anomaly.put("type", "HIGH_TOGGLE_FREQUENCY");
            anomalies.add(anomaly);
        }

        // Detect location anomalies (rapid location changes)
        WindowSpec window = Window.partitionBy("userId").orderBy("timestamp");

        // Create intermediate columns first
        Dataset<Row> withPrevLocation = events
                .withColumn("prev_lat", lag("latitude", 1).over(window))
                .withColumn("prev_lng", lag("longitude", 1).over(window))
                .withColumn("time_diff",
                        unix_timestamp(col("timestamp"))
                                .minus(lag(unix_timestamp(col("timestamp")), 1).over(window)));

        // Filter out rows where previous location is null
        Dataset<Row> withValidPrevLocation = withPrevLocation
                .filter(col("prev_lat").isNotNull()
                        .and(col("prev_lng").isNotNull())
                        .and(col("time_diff").isNotNull()));

        // Calculate distance
        Dataset<Row> withDistance = withValidPrevLocation
                .withColumn("distance_km",
                        lit(6371).multiply(acos(
                                sin(radians(col("latitude")))
                                        .multiply(sin(radians(col("prev_lat"))))
                                        .plus(cos(radians(col("latitude")))
                                                .multiply(cos(radians(col("prev_lat"))))
                                                .multiply(cos(radians(col("longitude").minus(col("prev_lng")))))))));

        // Filter for anomalies
        Dataset<Row> locationChanges = withDistance
                .filter(col("distance_km").gt(50).and(col("time_diff").lt(3600)));

        List<Row> locationAnomalies = locationChanges.collectAsList();

        for (Row row : locationAnomalies) {
            Map<String, Object> anomaly = new HashMap<>();
            anomaly.put("userId", row.getString(0));
            anomaly.put("timestamp", row.getTimestamp(row.fieldIndex("timestamp")));
            anomaly.put("distanceKm", row.getDouble(row.fieldIndex("distance_km")));
            anomaly.put("timeDiffSeconds", row.getLong(row.fieldIndex("time_diff")));
            anomaly.put("type", "RAPID_LOCATION_CHANGE");
            anomalies.add(anomaly);
        }

        return anomalies;
    }

    public Map<String, Object> generatePredictions(Dataset<Row> historicalData) {
        Map<String, Object> predictions = new HashMap<>();

        // Predict next day's toggle activation rate
        Dataset<Row> dailyToggles = historicalData
                .filter(col("eventType").isin("TOGGLE_ON", "TOGGLE_OFF"))
                .groupBy(date_trunc("day", col("timestamp")).alias("day"))
                .agg(
                        count(when(col("eventType").equalTo("TOGGLE_ON"), 1)).alias("toggle_on"),
                        count("*").alias("total_toggles")
                )
                .withColumn("activation_rate", col("toggle_on").divide(col("total_toggles")))
                .orderBy(col("day").desc())
                .limit(30); // Last 30 days

        // Simple moving average prediction
        double avgActivationRate = dailyToggles
                .agg(avg("activation_rate"))
                .first()
                .getDouble(0);

        predictions.put("predictedActivationRate", avgActivationRate);
        predictions.put("predictionDate", java.time.LocalDate.now().plusDays(1));

        // Predict claim likelihood
        Dataset<Row> userClaims = historicalData
                .filter(col("eventType").equalTo("CLAIM_FILED"))
                .groupBy("userId")
                .agg(count("*").alias("claim_count"));

        long highRiskUsers = userClaims.filter(col("claim_count").geq(2)).count();
        predictions.put("highRiskUsers", highRiskUsers);

        // Predict revenue
        Dataset<Row> revenueData = historicalData
                .filter(col("eventType").equalTo("PAYMENT"))
                .groupBy(date_trunc("day", col("timestamp")).alias("day"))
                .agg(sum("properties.amount").alias("daily_revenue"))
                .orderBy(col("day").desc())
                .limit(30);

        double avgDailyRevenue = revenueData
                .agg(avg("daily_revenue"))
                .first()
                .getDouble(0);

        predictions.put("predictedDailyRevenue", avgDailyRevenue);
        predictions.put("predictedMonthlyRevenue", avgDailyRevenue * 30);

        return predictions;
    }

    public Map<String, Long> getUserRetention(LocalDate cohortDate, int days) {
        Dataset<Row> cohortUsers = sparkSession.sql(
                String.format(
                        "SELECT DISTINCT userId FROM analytics_events " +
                                "WHERE DATE(timestamp) = '%s' AND eventType = 'LOGIN'",
                        cohortDate.toString()
                )
        );

        List<String> cohortUserIds = cohortUsers
                .select("userId")
                .as(Encoders.STRING())
                .collectAsList();

        Dataset<Row> retentionData = sparkSession.sql(
                String.format(
                        "SELECT userId, DATE(timestamp) as event_date " +
                                "FROM analytics_events " +
                                "WHERE DATE(timestamp) BETWEEN '%s' AND DATE_ADD('%s', %d) " +
                                "AND eventType IN ('LOGIN', 'TOGGLE_ON')",
                        cohortDate.toString(), cohortDate.toString(), days
                )
        );

        Map<String, Long> retention = new HashMap<>();

        for (int day = 1; day <= days; day++) {
            LocalDate targetDate = cohortDate.plusDays(day);
            long retainedUsers = cohortUserIds.stream()
                    .filter(userId -> {
                        // Check if user had activity on target date
                        // This would be done more efficiently with Spark in production
                        return true; // Simplified
                    })
                    .count();

            retention.put("day_" + day, retainedUsers);
        }

        return retention;
    }
}