package com.togglecover.partner.repository;

import com.togglecover.partner.model.WorkerManagement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkerManagementRepository extends MongoRepository<WorkerManagement, String> {

    Optional<WorkerManagement> findByPartnerIdAndWorkerId(String partnerId, String workerId);

    List<WorkerManagement> findByPartnerId(String partnerId);

    Page<WorkerManagement> findByPartnerId(String partnerId, Pageable pageable);

    List<WorkerManagement> findByPartnerIdAndStatus(String partnerId, WorkerManagement.WorkerStatus status);

    @Query("{ 'partnerId': ?0, 'zone.zoneId': ?1 }")
    List<WorkerManagement> findByPartnerIdAndZone_ZoneId(String partnerId, String zoneId);

    @Query("{ 'partnerId': ?0, 'department': ?1 }")
    List<WorkerManagement> findByPartnerIdAndDepartment(String partnerId, String department);

    @Query("{ 'partnerId': ?0, 'workerId': { $in: ?1 } }")
    List<WorkerManagement> findByPartnerIdAndWorkerIdIn(String partnerId, List<String> workerIds);

    @Query("{ 'partnerId': ?0, 'status': 'ACTIVE', 'coverageMetrics.coveragePercentage': { $gte: ?1 } }")
    List<WorkerManagement> findActiveWorkersWithMinCoverage(String partnerId, Double minCoverage);

    @Query("{ 'partnerId': ?0, 'status': 'ACTIVE', 'coverageMetrics.healthScore': { $gte: ?1 } }")
    List<WorkerManagement> findActiveWorkersWithMinHealthScore(String partnerId, Integer minHealthScore);

    @Query("{ 'partnerId': ?0, 'joiningDate': { $gte: ?1, $lte: ?2 } }")
    List<WorkerManagement> findByPartnerIdAndJoiningDateBetween(
            String partnerId, LocalDate startDate, LocalDate endDate);

    @Query("{ 'partnerId': ?0, 'terminationDate': { $gte: ?1 } }")
    List<WorkerManagement> findTerminatedWorkersAfterDate(String partnerId, LocalDate date);

    @Query("{ 'partnerId': ?0, 'coverageMetrics.totalClaims': { $gt: 0 } }")
    List<WorkerManagement> findWorkersWithClaims(String partnerId);

    @Query("{ 'userId': ?0 }")
    Optional<WorkerManagement> findByUserId(String userId);

    @Query("{ 'partnerId': ?0, 'status': 'ACTIVE', 'coverageMetrics.currentStreak': { $gte: ?1 } }")
    List<WorkerManagement> findWorkersWithStreak(String partnerId, Integer minStreak);

    long countByPartnerId(String partnerId);

    long countByPartnerIdAndStatus(String partnerId, WorkerManagement.WorkerStatus status);

    @Query(value = "{ 'partnerId': ?0 }", fields = "{ 'zone.zoneId': 1 }")
    List<WorkerManagement> findDistinctZonesByPartnerId(String partnerId);

    @Query(value = "{ 'partnerId': ?0 }", fields = "{ 'department': 1 }")
    List<WorkerManagement> findDistinctDepartmentsByPartnerId(String partnerId);
}