package com.togglecover.notification.repository;

import com.togglecover.notification.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findByUserId(String userId);

    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Notification> findByUserIdAndStatus(String userId, Notification.NotificationStatus status);

    List<Notification> findByType(String type);

    List<Notification> findByCategory(String category);

    List<Notification> findByPartnerId(String partnerId);

    @Query("{ 'userId': ?0, 'status': { $ne: 'READ' } }")
    List<Notification> findUnreadNotifications(String userId);

    @Query("{ 'status': 'PENDING', 'scheduledAt': { $lte: ?0 } }")
    List<Notification> findPendingNotifications(LocalDateTime now);

    @Query("{ 'status': 'FAILED', 'retryCount': { $lt: 3 } }")
    List<Notification> findFailedNotificationsForRetry();

    @Query("{ 'userId': ?0, 'createdAt': { $gte: ?1, $lte: ?2 } }")
    List<Notification> findByUserIdAndDateRange(String userId, LocalDateTime start, LocalDateTime end);

    @Query("{ 'status': 'SENT', 'sentAt': { $gte: ?0, $lte: ?1 } }")
    List<Notification> findSentNotificationsByDateRange(LocalDateTime start, LocalDateTime end);

    @Query("{ 'channels': ?0, 'status': 'SENT' }")
    List<Notification> findSentNotificationsByChannel(String channel);

    long countByUserId(String userId);

    long countByUserIdAndStatus(String userId, Notification.NotificationStatus status);

    Page<Notification> findByUserId(String userId, Pageable pageable);

    Page<Notification> findByStatus(Notification.NotificationStatus status, Pageable pageable);

    @Query("{ 'userId': ?0, 'category': ?1 }")
    Page<Notification> findByUserIdAndCategory(String userId, String category, Pageable pageable);

    void deleteByUserIdAndStatusAndCreatedAtBefore(String userId, Notification.NotificationStatus status,
                                                   LocalDateTime date);
}