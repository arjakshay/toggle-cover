package com.togglecover.analytics.repository;

import com.togglecover.analytics.model.AnalyticsEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AnalyticsEventRepository extends MongoRepository<AnalyticsEvent, String> {

    List<AnalyticsEvent> findByUserId(String userId);

    List<AnalyticsEvent> findByEventType(String eventType);

    @Query("{ 'userId': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findByUserIdAndTimestampBetween(String userId, LocalDateTime start, LocalDateTime end);

    @Query("{ 'eventType': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findByEventTypeAndTimestampBetween(String eventType, LocalDateTime start, LocalDateTime end);

    @Query("{ 'eventType': { $in: ?0 }, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findByEventTypeInAndTimestampBetween(List<String> eventTypes, LocalDateTime start, LocalDateTime end);

    @Query("{ 'timestamp': { $gte: ?0, $lte: ?1 } }")
    List<AnalyticsEvent> findByTimestampBetween(LocalDateTime start, LocalDateTime end);

    @Query(value = "{ 'timestamp': { $gte: ?0, $lte: ?1 } }", count = true)
    long countByTimestampBetween(LocalDateTime start, LocalDateTime end);

    @Query("{ 'eventType': { $in: ?0 }, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    long countByEventTypeInAndTimestampBetween(List<String> eventTypes, LocalDateTime start, LocalDateTime end);

    @Query("{ 'userId': ?0, 'eventType': ?1, 'timestamp': { $gte: ?2, $lte: ?3 } }")
    List<AnalyticsEvent> findByUserIdAndEventTypeAndTimestampBetween(String userId, String eventType,
                                                                     LocalDateTime start, LocalDateTime end);

    @Query("{ 'sessionId': ?0 }")
    List<AnalyticsEvent> findBySessionId(String sessionId);

    @Query("{ 'platform': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findByPlatformAndTimestampBetween(String platform, LocalDateTime start, LocalDateTime end);

    // Helper method for findByEventTypeAndDate - UPDATED
    default List<AnalyticsEvent> findByEventTypeAndDate(List<String> eventTypes, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        return findByEventTypeInAndTimestampBetween(eventTypes, start, end);
    }

    @Query("{ 'userId': ?0, 'timestamp': { $gte: ?1, $lt: ?2 } }")
    List<AnalyticsEvent> findByUserIdAndDate(String userId, LocalDateTime start, LocalDateTime end);

    // Aggregation queries
    @Query(value = "{ 'timestamp': { $gte: ?0, $lte: ?1 } }", fields = "{ 'userId': 1 }")
    List<AnalyticsEvent> findDistinctUsersByTimestampBetween(LocalDateTime start, LocalDateTime end);

    @Query(value = "{ 'timestamp': { $gte: ?0, $lte: ?1 } }", fields = "{ 'sessionId': 1 }")
    List<AnalyticsEvent> findDistinctSessionsByTimestampBetween(LocalDateTime start, LocalDateTime end);

    Page<AnalyticsEvent> findByUserId(String userId, Pageable pageable);

    Page<AnalyticsEvent> findByEventType(String eventType, Pageable pageable);

    long countByUserId(String userId);

    long countByEventType(String eventType);

    @Query("{ 'userId': ?0, 'eventType': ?1 }")
    long countByUserIdAndEventType(String userId, String eventType);

    // Location-based queries
    @Query("{ 'location': { $regex: ?0, $options: 'i' }, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findByLocationAndTimestampBetween(String location, LocalDateTime start, LocalDateTime end);

    @Query("{ 'latitude': { $exists: true }, 'longitude': { $exists: true }, 'timestamp': { $gte: ?0, $lte: ?1 } }")
    List<AnalyticsEvent> findGeoLocatedEventsByTimestampBetween(LocalDateTime start, LocalDateTime end);

    // Session-based queries
    @Query("{ 'sessionId': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<AnalyticsEvent> findBySessionIdAndTimestampBetween(String sessionId, LocalDateTime start, LocalDateTime end);
}