package com.dehaze.scheduler;

import com.dehaze.model.*;
import com.dehaze.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class LeaderboardScheduler {

    private final UserRepository userRepository;
    private final LeaderboardScoreRepository leaderboardScoreRepository;
    private final InterventionRepository interventionRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final CheckinRepository checkinRepository;

    /**
     * Recalculate leaderboard scores every hour.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void updateLeaderboard() {
        log.info("Starting leaderboard update");

        LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        LocalDateTime weekStartTime = weekStart.atStartOfDay();
        LocalDateTime monthStartTime = monthStart.atStartOfDay();

        List<User> users = userRepository.findAll();

        for (User user : users) {
            try {
                int weeklyXp = interventionRepository.sumXpEarnedSince(user.getId(), weekStartTime);
                weeklyXp += checkinRepository.sumXpEarnedSince(user.getId(), weekStartTime);

                int monthlyXp = interventionRepository.sumXpEarnedSince(user.getId(), monthStartTime);
                monthlyXp += checkinRepository.sumXpEarnedSince(user.getId(), monthStartTime);
                long badgeCount = userBadgeRepository.countByUserId(user.getId());

                // Weekly score
                LeaderboardScoreId weeklyId = new LeaderboardScoreId(user.getId(), weekStart, "weekly");
                LeaderboardScore weeklyScore = leaderboardScoreRepository
                        .findById(weeklyId)
                        .orElse(LeaderboardScore.builder()
                                .userId(user.getId())
                                .periodStart(weekStart)
                                .periodType("weekly")
                                .username(user.getUsername())
                                .build());

                weeklyScore.setWeeklyScore(weeklyXp);
                weeklyScore.setLevel(user.getLevel());
                weeklyScore.setStreak(user.getCurrentStreak());
                weeklyScore.setBadgeCount((int) badgeCount);
                weeklyScore.setUpdatedAt(LocalDateTime.now());
                leaderboardScoreRepository.save(weeklyScore);

                // Monthly score
                LeaderboardScoreId monthlyId = new LeaderboardScoreId(user.getId(), monthStart, "monthly");
                LeaderboardScore monthlyScore = leaderboardScoreRepository
                        .findById(monthlyId)
                        .orElse(LeaderboardScore.builder()
                                .userId(user.getId())
                                .periodStart(monthStart)
                                .periodType("monthly")
                                .username(user.getUsername())
                                .build());

                monthlyScore.setMonthlyScore(monthlyXp);
                monthlyScore.setWeeklyScore(weeklyXp);
                monthlyScore.setLevel(user.getLevel());
                monthlyScore.setStreak(user.getCurrentStreak());
                monthlyScore.setBadgeCount((int) badgeCount);
                monthlyScore.setUpdatedAt(LocalDateTime.now());
                leaderboardScoreRepository.save(monthlyScore);

            } catch (Exception e) {
                log.error("Failed to update leaderboard for user: {}", user.getId(), e);
            }
        }

        log.info("Leaderboard update complete for {} users", users.size());
    }
}
