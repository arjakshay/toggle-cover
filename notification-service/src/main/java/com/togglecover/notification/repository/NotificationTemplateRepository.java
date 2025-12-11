package com.togglecover.notification.repository;

import com.togglecover.notification.model.NotificationTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationTemplateRepository extends MongoRepository<NotificationTemplate, String> {

    Optional<NotificationTemplate> findByName(String name);

    Optional<NotificationTemplate> findByNameAndIsActiveTrue(String name);

    List<NotificationTemplate> findByCategory(String category);

    List<NotificationTemplate> findByType(String type);

    List<NotificationTemplate> findByEventType(String eventType);

    List<NotificationTemplate> findByIsActiveTrue();

    @Query("{ 'isActive': true, 'category': ?0 }")
    List<NotificationTemplate> findActiveTemplatesByCategory(String category);

    @Query("{ 'isActive': true, 'type': ?0 }")
    List<NotificationTemplate> findActiveTemplatesByType(String type);

    @Query("{ 'isActive': true, 'eventType': ?0 }")
    Optional<NotificationTemplate> findActiveTemplateByEventType(String eventType);

    @Query("{ 'isActive': true, 'name': { $regex: ?0, $options: 'i' } }")
    List<NotificationTemplate> searchActiveTemplatesByName(String name);
}