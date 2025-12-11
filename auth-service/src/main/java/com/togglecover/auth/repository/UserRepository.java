package com.togglecover.auth.repository;

import com.togglecover.auth.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByPhone(String phone);

    Optional<User> findByEmail(String email);

    List<User> findByRole(User.UserRole role);

    List<User> findByStatus(User.UserStatus status);

    List<User> findByCreatedAtAfter(LocalDateTime date);

    List<User> findByLastLoginAtBefore(LocalDateTime date);

    long countByRole(User.UserRole role);

    long countByStatus(User.UserStatus status);

    @Query("{ 'gigPlatforms': { $in: [?0] } }")
    List<User> findByGigPlatform(String gigPlatform);

    @Query("{ 'city': ?0 }")
    List<User> findByCity(String city);

    @Query("{ 'status': 'ACTIVE', 'lastLoginAt': { $lt: ?0 } }")
    List<User> findInactiveUsers(LocalDateTime cutoffDate);

    @Query("{ 'devices.deviceId': ?0 }")
    Optional<User> findByDeviceId(String deviceId);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    @Query(value = "{ 'phone': ?0 }", fields = "{ 'password': 0, 'devices': 0 }")
    Optional<User> findByPhoneExcludingSensitive(String phone);
}