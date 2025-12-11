package com.togglecover.user.service;

import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.user.dto.UserProfileDTO;
import com.togglecover.user.dto.UserProfileUpdateDTO;
import com.togglecover.user.model.UserProfile;
import com.togglecover.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final ModelMapper modelMapper;
    private final HealthScoreService healthScoreService;

    public UserProfileDTO getProfile(String userId) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for user: " + userId));

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO createOrUpdateProfile(String userId, UserProfileUpdateDTO updateDTO) {
        Optional<UserProfile> existingProfile = userProfileRepository.findByUserId(userId);

        UserProfile profile;
        if (existingProfile.isPresent()) {
            profile = existingProfile.get();
            updateProfileFromDTO(profile, updateDTO);
            profile.setUpdatedAt(LocalDateTime.now());
        } else {
            profile = modelMapper.map(updateDTO, UserProfile.class);
            profile.setUserId(userId);
            profile.setCreatedAt(LocalDateTime.now());
            profile.setUpdatedAt(LocalDateTime.now());

            // Initialize daily stats
            if (profile.getDailyStats() == null) {
                profile.setDailyStats(new UserProfile.DailyStats());
            }
        }

        profile = userProfileRepository.save(profile);
        log.info("Profile saved for user: {}", userId);

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO updateKYC(String userId, UserProfile.KYCStatus status, String documentUrl) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        profile.setKycStatus(status);
        if (status == UserProfile.KYCStatus.VERIFIED) {
            profile.setKycVerifiedAt(LocalDateTime.now());
        }

        profile.setUpdatedAt(LocalDateTime.now());
        profile = userProfileRepository.save(profile);

        log.info("KYC status updated for user {}: {}", userId, status);
        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO addFamilyMember(String userId, UserProfile.FamilyMember member) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if (profile.getFamilyMembers() == null) {
            profile.setFamilyMembers(new ArrayList<>());
        }

        profile.getFamilyMembers().add(member);
        profile.setUpdatedAt(LocalDateTime.now());

        profile = userProfileRepository.save(profile);
        log.info("Family member added for user {}: {}", userId, member.getName());

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO updateHealthMetrics(String userId, UserProfile.HealthMetrics metrics) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if (metrics.getHeightCm() != null && metrics.getWeightKg() != null) {
            double heightM = metrics.getHeightCm() / 100.0;
            double bmi = metrics.getWeightKg() / (heightM * heightM);
            metrics.setBmi(Math.round(bmi * 100.0) / 100.0);
        }

        profile.setHealthMetrics(metrics);
        profile.setUpdatedAt(LocalDateTime.now());

        profile = userProfileRepository.save(profile);
        log.info("Health metrics updated for user: {}", userId);

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO updateDailyStats(String userId, UserProfile.DailyStats stats) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if (profile.getDailyStats() == null) {
            profile.setDailyStats(stats);
        } else {
            UserProfile.DailyStats existing = profile.getDailyStats();
            if (stats.getCurrentSteps() != null) {
                existing.setCurrentSteps(stats.getCurrentSteps());
            }
            if (stats.getCurrentHydration() != null) {
                existing.setCurrentHydration(stats.getCurrentHydration());
            }
            if (stats.getCurrentSleepHours() != null) {
                existing.setCurrentSleepHours(stats.getCurrentSleepHours());
            }
            if (stats.getDailyHealthPoints() != null) {
                existing.setDailyHealthPoints(stats.getDailyHealthPoints());
                existing.setTotalHealthPoints(
                        (existing.getTotalHealthPoints() != null ? existing.getTotalHealthPoints() : 0)
                                + stats.getDailyHealthPoints()
                );
            }
            existing.setLastUpdated(LocalDate.now());
        }

        profile.setUpdatedAt(LocalDateTime.now());
        profile = userProfileRepository.save(profile);

        log.info("Daily stats updated for user: {}", userId);
        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO addHealthActivity(String userId, UserProfile.HealthActivity activity) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if (profile.getHealthActivities() == null) {
            profile.setHealthActivities(new ArrayList<>());
        }

        activity.setCompletedAt(LocalDateTime.now());
        profile.getHealthActivities().add(activity);
        profile.setUpdatedAt(LocalDateTime.now());

        profile = userProfileRepository.save(profile);
        log.info("Health activity added for user {}: {}", userId, activity.getType());

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO addDocument(String userId, UserProfile.Document document) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if (profile.getDocuments() == null) {
            profile.setDocuments(new ArrayList<>());
        }

        document.setUploadedAt(LocalDateTime.now());
        if (document.getVerificationStatus() == null) {
            document.setVerificationStatus("PENDING");
        }

        profile.getDocuments().add(document);
        profile.setUpdatedAt(LocalDateTime.now());

        profile = userProfileRepository.save(profile);
        log.info("Document added for user {}: {}", userId, document.getType());

        return enrichProfileWithCalculatedFields(profile);
    }

    @Transactional
    public UserProfileDTO updatePhoneNumber(String userId, String phone) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        profile.setPhone(phone);
        profile.setUpdatedAt(LocalDateTime.now());

        profile = userProfileRepository.save(profile);
        log.info("Phone number updated for user {}: {}", userId, phone);

        return enrichProfileWithCalculatedFields(profile);
    }

    public UserProfileDTO getProfileByPhone(String phone) {
        UserProfile profile = userProfileRepository.findByAddressCity(phone) // Note: This query needs to be updated
                .stream()
                .filter(p -> phone.equals(p.getPhone()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for phone: " + phone));

        return enrichProfileWithCalculatedFields(profile);
    }

    private void updateProfileFromDTO(UserProfile profile, UserProfileUpdateDTO dto) {
        if (dto.getFullName() != null) profile.setFullName(dto.getFullName());
        if (dto.getPhone() != null) profile.setPhone(dto.getPhone());
        if (dto.getDateOfBirth() != null) profile.setDateOfBirth(dto.getDateOfBirth());
        if (dto.getGender() != null) profile.setGender(dto.getGender());
        if (dto.getEmail() != null) profile.setEmail(dto.getEmail());
        if (dto.getAddress() != null) profile.setAddress(dto.getAddress());
        if (dto.getGigPlatforms() != null) profile.setGigPlatforms(dto.getGigPlatforms());
        if (dto.getPrimaryPlatform() != null) profile.setPrimaryPlatform(dto.getPrimaryPlatform());
        if (dto.getHealthMetrics() != null) profile.setHealthMetrics(dto.getHealthMetrics());
    }

    private UserProfileDTO enrichProfileWithCalculatedFields(UserProfile profile) {
        UserProfileDTO dto = modelMapper.map(profile, UserProfileDTO.class);

        // Calculate health score
        Integer healthScore = healthScoreService.calculateHealthScore(profile);
        dto.setHealthScore(healthScore);

        // Set total health points
        if (profile.getDailyStats() != null) {
            dto.setTotalHealthPoints(profile.getDailyStats().getTotalHealthPoints());
        }

        // Calculate average daily steps (would need historical data)
        dto.setAverageDailySteps(calculateAverageDailySteps(profile));

        return dto;
    }

    private Double calculateAverageDailySteps(UserProfile profile) {
        // This would require fetching historical step data
        // For now, return current day's steps or 0
        if (profile.getDailyStats() != null && profile.getDailyStats().getCurrentSteps() != null) {
            return profile.getDailyStats().getCurrentSteps().doubleValue();
        }
        return 0.0;
    }
}