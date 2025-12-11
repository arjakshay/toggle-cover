package com.togglecover.user.repository;

import com.togglecover.user.model.DailyToggle;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyToggleRepository extends MongoRepository<DailyToggle, String> {

    Optional<DailyToggle> findByUserIdAndDate(String userId, LocalDate date);

    List<DailyToggle> findByUserIdAndDateBetween(String userId, LocalDate startDate, LocalDate endDate);

    List<DailyToggle> findByUserIdAndIsActive(String userId, Boolean isActive);

    @Query("{ 'date': ?0, 'isActive': true }")
    List<DailyToggle> findActiveTogglesByDate(LocalDate date);

    @Query("{ 'date': ?0, 'isActive': true, 'userId': { $in: ?1 } }")
    List<DailyToggle> findActiveTogglesByDateAndUserIds(LocalDate date, List<String> userIds);

    @Query("{ 'date': ?0, 'userId': { $in: ?1 } }")
    List<DailyToggle> findByDateAndUserIds(LocalDate date, List<String> userIds);

    @Query("{ 'userId': ?0, 'isActive': true, 'date': { $gte: ?1, $lte: ?2 } }")
    List<DailyToggle> findActiveTogglesInDateRange(String userId, LocalDate startDate, LocalDate endDate);

    @Query(value = "{ 'userId': ?0, 'isActive': true }", sort = "{ 'date': -1 }")
    List<DailyToggle> findRecentActiveToggles(String userId, int limit);

    long countByUserIdAndIsActive(String userId, Boolean isActive);

    long countByDateAndIsActive(LocalDate date, Boolean isActive);

    @Query("{ 'date': { $gte: ?0, $lte: ?1 }, 'isActive': true }")
    long countActiveTogglesInDateRange(LocalDate startDate, LocalDate endDate);

    @Query("{ 'toggledOnLat': { $gte: ?0, $lte: ?2 }, 'toggledOnLng': { $gte: ?1, $lte: ?3 }, 'date': ?4, 'isActive': true }")
    List<DailyToggle> findActiveTogglesInArea(Double minLat, Double minLng, Double maxLat, Double maxLng, LocalDate date);
}