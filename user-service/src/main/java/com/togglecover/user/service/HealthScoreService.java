package com.togglecover.user.service;

import com.togglecover.user.model.UserProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class HealthScoreService {

    public Integer calculateHealthScore(UserProfile profile) {
        int score = 50; // Base score

        // Add points for daily activities
        if (profile.getDailyStats() != null) {
            // Steps contribution (max 20 points)
            int stepsPoints = calculateStepsPoints(profile.getDailyStats().getCurrentSteps());
            score += stepsPoints;

            // Hydration contribution (max 10 points)
            int hydrationPoints = calculateHydrationPoints(profile.getDailyStats().getCurrentHydration());
            score += hydrationPoints;

            // Sleep contribution (max 10 points)
            int sleepPoints = calculateSleepPoints(profile.getDailyStats().getCurrentSleepHours());
            score += sleepPoints;
        }

        // Deduct points for health risks
        if (profile.getHealthMetrics() != null) {
            if (Boolean.TRUE.equals(profile.getHealthMetrics().getSmokes())) {
                score -= 15;
            }
            if (Boolean.TRUE.equals(profile.getHealthMetrics().getHasChronicIllness())) {
                score -= 10;
            }
            if (Boolean.TRUE.equals(profile.getHealthMetrics().getHospitalizedLastYear())) {
                score -= 5;
            }

            // BMI impact
            if (profile.getHealthMetrics().getBmi() != null) {
                score += calculateBMIPoints(profile.getHealthMetrics().getBmi());
            }
        }

        // Ensure score is between 0 and 100
        score = Math.max(0, Math.min(100, score));

        log.debug("Calculated health score for user {}: {}", profile.getUserId(), score);
        return score;
    }

    private int calculateStepsPoints(Integer steps) {
        if (steps == null) return 0;

        if (steps >= 10000) return 20;
        if (steps >= 8000) return 15;
        if (steps >= 6000) return 10;
        if (steps >= 4000) return 5;
        return 0;
    }

    private int calculateHydrationPoints(Integer hydration) {
        if (hydration == null) return 0;

        if (hydration >= 8) return 10;
        if (hydration >= 6) return 7;
        if (hydration >= 4) return 4;
        if (hydration >= 2) return 2;
        return 0;
    }

    private int calculateSleepPoints(Integer sleepHours) {
        if (sleepHours == null) return 0;

        if (sleepHours >= 8) return 10;
        if (sleepHours >= 7) return 7;
        if (sleepHours >= 6) return 4;
        if (sleepHours >= 5) return 2;
        return 0;
    }

    private int calculateBMIPoints(Double bmi) {
        if (bmi == null) return 0;

        if (bmi >= 18.5 && bmi <= 24.9) {
            return 10; // Normal weight
        } else if ((bmi >= 17.0 && bmi < 18.5) || (bmi > 24.9 && bmi <= 27.0)) {
            return 0; // Underweight or overweight
        } else if ((bmi >= 16.0 && bmi < 17.0) || (bmi > 27.0 && bmi <= 30.0)) {
            return -5; // Moderately underweight or obese
        } else {
            return -10; // Severely underweight or obese
        }
    }

    public Integer getHealthScore(String userId) {
        // This would fetch the profile and calculate score
        // For now, return a default score
        return 75;
    }
}