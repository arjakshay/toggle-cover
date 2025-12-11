package com.togglecover.analytics.repository;

import com.togglecover.analytics.model.DashboardMetrics;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DashboardMetricsRepository extends MongoRepository<DashboardMetrics, String> {

    Optional<DashboardMetrics> findByDateAndPeriod(LocalDate date, String period);

    List<DashboardMetrics> findByDateBetween(LocalDate startDate, LocalDate endDate);

    List<DashboardMetrics> findByPeriod(String period);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'period': ?2 }")
    List<DashboardMetrics> findByDateBetweenAndPeriod(LocalDate startDate, LocalDate endDate, String period);

    @Query("{ 'date': ?0 }")
    List<DashboardMetrics> findAllByDate(LocalDate date);

    @Query("{ 'date': { $gte: ?0 } }")
    List<DashboardMetrics> findFromDate(LocalDate fromDate);

    @Query("{ 'date': { $lte: ?0 } }")
    List<DashboardMetrics> findUntilDate(LocalDate untilDate);

    @Query(value = "{ 'date': { $gte: ?0, $lte: ?1 } }", sort = "{ 'date': 1 }")
    List<DashboardMetrics> findOrderedByDate(LocalDate startDate, LocalDate endDate);

    @Query("{ 'period': ?0, 'date': { $gte: ?1, $lte: ?2 } }")
    List<DashboardMetrics> findByPeriodAndDateBetween(String period, LocalDate startDate, LocalDate endDate);

    void deleteByDateBefore(LocalDate date);

    void deleteByPeriodAndDateBefore(String period, LocalDate date);

    long countByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'period': 'DAILY' }")
    List<DashboardMetrics> findDailyMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'period': 'WEEKLY' }")
    List<DashboardMetrics> findWeeklyMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'period': 'MONTHLY' }")
    List<DashboardMetrics> findMonthlyMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    Optional<DashboardMetrics> findFirstByOrderByDateDesc();

    Optional<DashboardMetrics> findFirstByPeriodOrderByDateDesc(String period);

    // Metrics filtering
    @Query("{ 'date': ?0, 'period': ?1, 'totalUsers': { $gt: ?2 } }")
    List<DashboardMetrics> findByDateAndPeriodAndMinUsers(LocalDate date, String period, Integer minUsers);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'toggleActivationRate': { $gte: ?2 } }")
    List<DashboardMetrics> findByDateBetweenAndMinActivationRate(LocalDate startDate, LocalDate endDate, Double minRate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'claimsRatio': { $lte: ?2 } }")
    List<DashboardMetrics> findByDateBetweenAndMaxClaimsRatio(LocalDate startDate, LocalDate endDate, BigDecimal maxRatio);

    // For financial analysis
    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'totalPremiumCollected': { $gt: 0 } }")
    List<DashboardMetrics> findRevenueMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'totalClaimsPaid': { $gt: 0 } }")
    List<DashboardMetrics> findClaimsMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    // For partner analysis
    @Query("{ 'date': ?0, 'partnerMetrics': { $exists: true, $ne: {} } }")
    List<DashboardMetrics> findByDateWithPartnerMetrics(LocalDate date);

    // For risk analysis
    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'highRiskUsers': { $gt: 0 } }")
    List<DashboardMetrics> findRiskMetricsByDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'anomalyCount': { $gt: 0 } }")
    List<DashboardMetrics> findAnomalyMetricsByDateBetween(LocalDate startDate, LocalDate endDate);
}