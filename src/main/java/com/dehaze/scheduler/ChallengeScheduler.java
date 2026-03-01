package com.dehaze.scheduler;

import com.dehaze.model.Challenge;
import com.dehaze.repository.ChallengeRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChallengeScheduler {

    private static final String[] DAILY_METRICS = {
            "interventions_completed", "focus_minutes", "no_social_media_hours"
    };
    private static final String[] WEEKLY_METRICS = {
            "total_interventions", "streak_days", "reduced_screen_time"
    };

    private final ChallengeRepository challengeRepository;
    private final UserRepository userRepository;

    /**
     * Generate daily challenges at 6 AM every day.
     */
    @Scheduled(cron = "0 0 6 * * *")
    @Transactional
    public void generateDailyChallenges() {
        log.info("Generating daily challenges");

        List<UUID> userIds = userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getOnboardingComplete()))
                .map(u -> u.getId())
                .toList();

        for (UUID userId : userIds) {
            try {
                // Check if user already has active daily challenges
                List<Challenge> existing = challengeRepository.findActiveDailyChallenges(userId, LocalDateTime.now());
                if (existing.size() >= 3) continue; // Max 3 active daily challenges

                int needed = 3 - existing.size();
                for (int i = 0; i < needed; i++) {
                    String metric = DAILY_METRICS[ThreadLocalRandom.current().nextInt(DAILY_METRICS.length)];
                    int target = switch (metric) {
                        case "interventions_completed" -> ThreadLocalRandom.current().nextInt(3, 8);
                        case "focus_minutes" -> ThreadLocalRandom.current().nextInt(30, 120);
                        case "no_social_media_hours" -> ThreadLocalRandom.current().nextInt(2, 6);
                        default -> 5;
                    };

                    Challenge challenge = Challenge.builder()
                            .type("daily")
                            .title(generateTitle(metric, target))
                            .description(generateDescription(metric, target))
                            .targetMetric(metric)
                            .targetValue(target)
                            .xpReward(25)
                            .assignedTo(userId)
                            .status("active")
                            .startsAt(LocalDateTime.now())
                            .expiresAt(LocalDateTime.now().plusDays(1).withHour(23).withMinute(59))
                            .build();

                    challengeRepository.save(challenge);
                }
            } catch (Exception e) {
                log.error("Failed to generate daily challenges for user: {}", userId, e);
            }
        }

        log.info("Daily challenge generation complete");
    }

    /**
     * Generate weekly challenges every Monday at 6 AM.
     */
    @Scheduled(cron = "0 0 6 * * MON")
    @Transactional
    public void generateWeeklyChallenges() {
        log.info("Generating weekly challenges");

        List<UUID> userIds = userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getOnboardingComplete()))
                .map(u -> u.getId())
                .toList();

        for (UUID userId : userIds) {
            try {
                List<Challenge> existing = challengeRepository.findActiveWeeklyChallenges(userId, LocalDateTime.now());
                if (!existing.isEmpty()) continue;

                String metric = WEEKLY_METRICS[ThreadLocalRandom.current().nextInt(WEEKLY_METRICS.length)];
                int target = switch (metric) {
                    case "total_interventions" -> ThreadLocalRandom.current().nextInt(15, 35);
                    case "streak_days" -> 7;
                    case "reduced_screen_time" -> ThreadLocalRandom.current().nextInt(10, 30);
                    default -> 20;
                };

                Challenge challenge = Challenge.builder()
                        .type("weekly")
                        .title(generateTitle(metric, target))
                        .description(generateDescription(metric, target))
                        .targetMetric(metric)
                        .targetValue(target)
                        .xpReward(100)
                        .assignedTo(userId)
                        .status("active")
                        .startsAt(LocalDateTime.now())
                        .expiresAt(LocalDateTime.now().plusDays(7))
                        .build();

                challengeRepository.save(challenge);
            } catch (Exception e) {
                log.error("Failed to generate weekly challenge for user: {}", userId, e);
            }
        }

        log.info("Weekly challenge generation complete");
    }

    /**
     * Expire overdue challenges at midnight.
     */
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void expireOverdueChallenges() {
        log.info("Expiring overdue challenges");
        // Handled by filtering on expiresAt in queries; could also batch-update:
        // For now, cron checks are implicit via the repository query filters.
    }

    private String generateTitle(String metric, int target) {
        return switch (metric) {
            case "interventions_completed" -> "Complete " + target + " interventions";
            case "focus_minutes" -> "Focus for " + target + " minutes";
            case "no_social_media_hours" -> "Stay off social media for " + target + " hours";
            case "total_interventions" -> "Complete " + target + " interventions this week";
            case "streak_days" -> "Maintain a " + target + "-day streak";
            case "reduced_screen_time" -> "Reduce screen time by " + target + "%";
            default -> "Complete the challenge";
        };
    }

    private String generateDescription(String metric, int target) {
        return switch (metric) {
            case "interventions_completed" -> "Complete " + target + " phone-away interventions today.";
            case "focus_minutes" -> "Spend " + target + " total minutes away from your phone today.";
            case "no_social_media_hours" -> "Avoid social media apps for " + target + " consecutive hours.";
            case "total_interventions" -> "Complete " + target + " total interventions by end of week.";
            case "streak_days" -> "Keep your daily streak going for a full week!";
            case "reduced_screen_time" -> "Reduce your average screen time by " + target + "% compared to last week.";
            default -> "Complete this challenge to earn XP!";
        };
    }
}
