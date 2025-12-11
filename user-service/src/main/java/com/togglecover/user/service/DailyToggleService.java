package com.togglecover.user.service;

import com.togglecover.common.exception.ResourceNotFoundException;
import com.togglecover.user.dto.DailyToggleDTO;
import com.togglecover.user.dto.ToggleRequest;
import com.togglecover.user.model.DailyToggle;
import com.togglecover.user.repository.DailyToggleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DailyToggleService {

    private final DailyToggleRepository toggleRepository;
    private final ModelMapper modelMapper;
    private final PremiumCalculator premiumCalculator;
    private final NotificationService notificationService;

    @Transactional
    public DailyToggleDTO toggleOn(ToggleRequest request) {
        LocalDate today = LocalDate.now();

        Optional<DailyToggle> existingToggle = toggleRepository.findByUserIdAndDate(
                request.getUserId(), today
        );

        if (existingToggle.isPresent()) {
            DailyToggle toggle = existingToggle.get();
            if (toggle.getIsActive()) {
                throw new IllegalStateException("Coverage is already active for today");
            }

            toggle.setIsActive(true);
            toggle.setToggledOnAt(LocalDateTime.now());
            toggle.setToggledOnLocation(request.getLocation());
            toggle.setToggledOnLat(request.getLatitude());
            toggle.setToggledOnLng(request.getLongitude());
            toggle.setUpdatedAt(LocalDateTime.now());

            toggle = toggleRepository.save(toggle);

            // Send notification
            notificationService.sendToggleOnNotification(request.getUserId());

            return modelMapper.map(toggle, DailyToggleDTO.class);
        }

        // Calculate premium based on various factors
        Double premium = premiumCalculator.calculatePremium(
                request.getUserId(),
                request.getLatitude(),
                request.getLongitude()
        );

        DailyToggle newToggle = DailyToggle.builder()
                .userId(request.getUserId())
                .date(today)
                .isActive(true)
                .toggledOnAt(LocalDateTime.now())
                .toggledOnLocation(request.getLocation())
                .toggledOnLat(request.getLatitude())
                .toggledOnLng(request.getLongitude())
                .premiumAmount(premium)
                .premiumReason("BASE") // Will be calculated
                .healthScore(calculateHealthScore(request.getUserId()))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        newToggle = toggleRepository.save(newToggle);

        // Publish toggle event
        // kafkaTemplate.send("toggle-events", new ToggleEvent(request.getUserId(), "ON", premium));

        // Send notification
        notificationService.sendToggleOnNotification(request.getUserId());

        log.info("User {} toggled ON coverage for {}", request.getUserId(), today);

        return modelMapper.map(newToggle, DailyToggleDTO.class);
    }

    @Transactional
    public DailyToggleDTO toggleOff(String userId, ToggleRequest request) {
        LocalDate today = LocalDate.now();

        DailyToggle toggle = toggleRepository.findByUserIdAndDate(userId, today)
                .orElseThrow(() -> new ResourceNotFoundException("No active toggle found for today"));

        if (!toggle.getIsActive()) {
            throw new IllegalStateException("Coverage is already inactive for today");
        }

        toggle.setIsActive(false);
        toggle.setToggledOffAt(LocalDateTime.now());
        toggle.setToggledOffLocation(request.getLocation());
        toggle.setToggledOffLat(request.getLatitude());
        toggle.setToggledOffLng(request.getLongitude());
        toggle.setUpdatedAt(LocalDateTime.now());

        toggle = toggleRepository.save(toggle);

        // Send notification
        notificationService.sendToggleOffNotification(userId);

        log.info("User {} toggled OFF coverage for {}", userId, today);

        return modelMapper.map(toggle, DailyToggleDTO.class);
    }

    public DailyToggleDTO getTodayToggle(String userId) {
        LocalDate today = LocalDate.now();

        DailyToggle toggle = toggleRepository.findByUserIdAndDate(userId, today)
                .orElse(DailyToggle.builder()
                        .userId(userId)
                        .date(today)
                        .isActive(false)
                        .build());

        return modelMapper.map(toggle, DailyToggleDTO.class);
    }

    public List<DailyToggleDTO> getToggleHistory(String userId, LocalDate startDate, LocalDate endDate) {
        List<DailyToggle> toggles = toggleRepository.findByUserIdAndDateBetween(
                userId, startDate, endDate
        );

        return toggles.stream()
                .map(toggle -> modelMapper.map(toggle, DailyToggleDTO.class))
                .collect(Collectors.toList());
    }

    public Integer getCurrentStreak(String userId) {
        LocalDate today = LocalDate.now();
        Integer streak = 0;

        for (int i = 0; i < 30; i++) {
            LocalDate date = today.minusDays(i);
            Optional<DailyToggle> toggle = toggleRepository.findByUserIdAndDate(userId, date);

            if (toggle.isPresent() && toggle.get().getIsActive()) {
                streak++;
            } else {
                break;
            }
        }

        return streak;
    }

    public Double getMonthlyPremium(String userId, int year, int month) {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        List<DailyToggle> toggles = toggleRepository.findByUserIdAndDateBetween(
                userId, startDate, endDate
        );

        return toggles.stream()
                .filter(DailyToggle::getIsActive)
                .mapToDouble(DailyToggle::getPremiumAmount)
                .sum();
    }

    private Integer calculateHealthScore(String userId) {
        // Implement health score calculation based on:
        // 1. Daily steps
        // 2. Health quiz participation
        // 3. Hydration tracking
        // 4. Historical toggle consistency

        // For now, return a default score
        return 75;
    }
}