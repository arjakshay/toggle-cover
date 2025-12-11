package com.togglecover.notification.repository;

import com.togglecover.notification.model.UserDevice;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserDeviceRepository extends MongoRepository<UserDevice, String> {

    List<UserDevice> findByUserId(String userId);

    List<UserDevice> findByUserIdAndActiveTrue(String userId);

    Optional<UserDevice> findByUserIdAndFcmToken(String userId, String fcmToken);

    Optional<UserDevice> findByFcmToken(String fcmToken);

    @Query(value = "{'userId': ?0, 'active': true}", count = true)
    int countByUserIdAndActiveTrue(String userId);

    Optional<UserDevice> findByUserIdAndDeviceType(String userId, String deviceType);

    @Query("{'active': true, 'deviceType': ?0}")
    List<UserDevice> findActiveDevicesByType(String deviceType);

    @Query("{'userId': ?0, 'active': true, 'deviceType': ?1}")
    List<UserDevice> findActiveDevicesByUserAndType(String userId, String deviceType);

    @Query("{'active': true, 'updatedAt': {$lt: ?0}}")
    List<UserDevice> findInactiveDevicesSince(LocalDateTime date);

    void deleteByUserIdAndActiveFalse(String userId);
}