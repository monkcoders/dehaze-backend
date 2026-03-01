package com.dehaze.service;

import com.dehaze.dto.response.LeaderboardEntryResponse;
import com.dehaze.dto.response.MyRankResponse;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.LeaderboardScore;
import com.dehaze.model.Friendship;
import com.dehaze.model.User;
import com.dehaze.repository.FriendshipRepository;
import com.dehaze.repository.LeaderboardScoreRepository;
import com.dehaze.repository.UserBadgeRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaderboardService {

    private final LeaderboardScoreRepository leaderboardScoreRepository;
    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final UserBadgeRepository userBadgeRepository;

    @Transactional(readOnly = true)
    public Page<LeaderboardEntryResponse> getGlobalLeaderboard(String periodType, Pageable pageable) {
        LocalDate periodStart = calculatePeriodStart(periodType);

        Page<LeaderboardScore> scores = leaderboardScoreRepository
                .findByPeriodTypeAndPeriodStartOrderByWeeklyScoreDesc(periodType, periodStart, pageable);

        AtomicLong rank = new AtomicLong(pageable.getOffset() + 1);
        return scores.map(score -> mapToEntry(score, rank.getAndIncrement()));
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getFriendsLeaderboard(UUID userId) {
        LocalDate periodStart = calculatePeriodStart("weekly");

        // Get all friend IDs
        List<Friendship> friendships = friendshipRepository.findAcceptedFriendships(userId);
        List<UUID> friendIds = new ArrayList<>();
        friendIds.add(userId); // Include self
        for (Friendship f : friendships) {
            friendIds.add(f.getUserId().equals(userId) ? f.getFriendId() : f.getUserId());
        }

        List<LeaderboardScore> scores = leaderboardScoreRepository
                .findByPeriodAndUserIds("weekly", periodStart, friendIds);

        AtomicLong rank = new AtomicLong(1);
        return scores.stream()
                .map(score -> mapToEntry(score, rank.getAndIncrement()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MyRankResponse getMyRank(UUID userId) {
        LocalDate weekStart = calculatePeriodStart("weekly");
        LocalDate monthStart = calculatePeriodStart("monthly");

        var weeklyScore = leaderboardScoreRepository
                .findByUserIdAndPeriodTypeAndPeriodStart(userId, "weekly", weekStart);
        var monthlyScore = leaderboardScoreRepository
                .findByUserIdAndPeriodTypeAndPeriodStart(userId, "monthly", monthStart);

        int wScore = weeklyScore.map(LeaderboardScore::getWeeklyScore).orElse(0);
        int mScore = monthlyScore.map(LeaderboardScore::getMonthlyScore).orElse(0);

        long globalRank = leaderboardScoreRepository.calculateRank("weekly", weekStart, wScore);

        // Friends rank
        List<Friendship> friendships = friendshipRepository.findAcceptedFriendships(userId);
        List<UUID> friendIds = new ArrayList<>();
        friendIds.add(userId);
        for (Friendship f : friendships) {
            friendIds.add(f.getUserId().equals(userId) ? f.getFriendId() : f.getUserId());
        }
        List<LeaderboardScore> friendScores = leaderboardScoreRepository
                .findByPeriodAndUserIds("weekly", weekStart, friendIds);

        long friendsRank = friendScores.stream()
                .filter(s -> s.getWeeklyScore() > wScore)
                .count() + 1;

        return MyRankResponse.builder()
                .globalRank(globalRank)
                .friendsRank(friendsRank)
                .weeklyScore(wScore)
                .monthlyScore(mScore)
                .build();
    }

    // ── Helpers ──────────────────────────────────────────────

    private LocalDate calculatePeriodStart(String periodType) {
        LocalDate now = LocalDate.now();
        return switch (periodType) {
            case "weekly" -> now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "monthly" -> now.withDayOfMonth(1);
            default -> now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        };
    }

    private LeaderboardEntryResponse mapToEntry(LeaderboardScore score, long rank) {
        return LeaderboardEntryResponse.builder()
                .rank(rank)
                .userId(score.getUserId())
                .username(score.getUsername())
                .weeklyScore(score.getWeeklyScore())
                .level(score.getLevel())
                .streak(score.getStreak())
                .badgeCount(score.getBadgeCount())
                .build();
    }
}
