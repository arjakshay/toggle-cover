package com.togglecover.user.repository;

import com.togglecover.user.model.UserProfile;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserProfileRepository extends MongoRepository<UserProfile, String> {

    Optional<UserProfile> findByUserId(String userId);

    // Add this method to find by phone
    @Query("{ 'phone': ?0 }")
    Optional<UserProfile> findByPhone(String phone);

    List<UserProfile> findByCity(String city);

    List<UserProfile> findByKycStatus(UserProfile.KYCStatus kycStatus);

    @Query("{ 'gigPlatforms': { $in: [?0] } }")
    List<UserProfile> findByGigPlatform(String gigPlatform);

    @Query("{ 'healthMetrics.hasChronicIllness': true }")
    List<UserProfile> findUsersWithChronicIllness();

    @Query("{ 'dateOfBirth': { $gte: ?0 } }")
    List<UserProfile> findUsersBornAfter(LocalDate date);

    @Query("{ 'address.city': ?0 }")
    List<UserProfile> findByAddressCity(String city);

    boolean existsByUserId(String userId);

    boolean existsByAadhaarNumber(String aadhaarNumber);

    boolean existsByPanNumber(String panNumber);

    // Add this method
    boolean existsByPhone(String phone);
}