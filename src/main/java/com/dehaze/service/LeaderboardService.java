package com.dehaze.service;

import com.dehaze.dto.response.LeaderboardEntryResponse;
import com.dehaze.dto.response.MyRankResponse;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.LeaderboardScore;
import com.dehaze.model.Friendship;
import com.dehaze.model.User;
import com.dehaze.repository.FriendshipRepository;
import com.dehaze.repository.CheckinRepository;
import com.dehaze.repository.InterventionRepository;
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
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaderboardService {

    private final LeaderboardScoreRepository leaderboardScoreRepository;
    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final CheckinRepository checkinRepository;
    private final InterventionRepository interventionRepository;

    @Transactional(readOnly = true)
    public Page<LeaderboardEntryResponse> getGlobalLeaderboard(String periodType, Pageable pageable) {
        LocalDate periodStart = calculatePeriodStart(periodType);
        List<LeaderboardEntryResponse> allEntries = buildGlobalEntries(periodStart);

        int start = (int) Math.min(pageable.getOffset(), allEntries.size());
        int end = (int) Math.min(start + pageable.getPageSize(), allEntries.size());
        return new org.springframework.data.domain.PageImpl<>(allEntries.subList(start, end), pageable, allEntries.size());
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getFriendsLeaderboard(UUID userId) {
        List<UUID> friendIds = buildFriendIds(userId);
        List<LeaderboardEntryResponse> entries = buildEntriesForUserIds(friendIds);
        return entries;
    }

    @Transactional(readOnly = true)
    public MyRankResponse getMyRank(UUID userId) {
        List<LeaderboardEntryResponse> globalEntries = buildGlobalEntries(calculatePeriodStart("weekly"));
        long globalRank = findRank(globalEntries, userId);

        List<LeaderboardEntryResponse> friendsEntries = buildEntriesForUserIds(buildFriendIds(userId));
        long friendsRank = findRank(friendsEntries, userId);

        int wScore = scoreFor(userId, calculatePeriodStart("weekly").atStartOfDay());
        int mScore = scoreFor(userId, calculatePeriodStart("monthly").atStartOfDay());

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

    private List<UUID> buildFriendIds(UUID userId) {
        List<Friendship> friendships = friendshipRepository.findAcceptedFriendships(userId);
        List<UUID> friendIds = new ArrayList<>();
        friendIds.add(userId);
        for (Friendship f : friendships) {
            friendIds.add(f.getUserId().equals(userId) ? f.getFriendId() : f.getUserId());
        }
        return friendIds.stream().distinct().toList();
    }

    private List<LeaderboardEntryResponse> buildGlobalEntries(LocalDate periodStart) {
        List<User> users = userRepository.findAll();
        List<LeaderboardEntryResponse> entries = buildEntriesFromUsers(users, periodStart.atStartOfDay());
        entries.sort(Comparator.comparing(LeaderboardEntryResponse::getWeeklyScore, Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
        AtomicLong rank = new AtomicLong(1);
        return entries.stream()
                .map(entry -> LeaderboardEntryResponse.builder()
                        .rank(rank.getAndIncrement())
                        .userId(entry.getUserId())
                        .username(entry.getUsername())
                        .weeklyScore(entry.getWeeklyScore())
                        .level(entry.getLevel())
                        .streak(entry.getStreak())
                        .badgeCount(entry.getBadgeCount())
                        .topBadgeIcons(entry.getTopBadgeIcons())
                        .build())
                .collect(Collectors.toList());
    }

    private List<LeaderboardEntryResponse> buildEntriesForUserIds(List<UUID> userIds) {
        List<User> users = userRepository.findAllById(userIds);
        List<LeaderboardEntryResponse> entries = buildEntriesFromUsers(users, calculatePeriodStart("weekly").atStartOfDay());
        entries.sort(Comparator.comparing(LeaderboardEntryResponse::getWeeklyScore, Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
        AtomicLong rank = new AtomicLong(1);
        return entries.stream()
                .map(entry -> LeaderboardEntryResponse.builder()
                        .rank(rank.getAndIncrement())
                        .userId(entry.getUserId())
                        .username(entry.getUsername())
                        .weeklyScore(entry.getWeeklyScore())
                        .level(entry.getLevel())
                        .streak(entry.getStreak())
                        .badgeCount(entry.getBadgeCount())
                        .topBadgeIcons(entry.getTopBadgeIcons())
                        .build())
                .collect(Collectors.toList());
    }

    private List<LeaderboardEntryResponse> buildEntriesFromUsers(List<User> users, LocalDateTime since) {
        return users.stream()
                .map(user -> LeaderboardEntryResponse.builder()
                        .userId(user.getId())
                        .username(user.getUsername())
                        .weeklyScore(scoreFor(user.getId(), since))
                        .level(user.getLevel())
                        .streak(user.getCurrentStreak())
                        .badgeCount((int) userBadgeRepository.countByUserId(user.getId()))
                        .topBadgeIcons(java.util.Collections.emptyList())
                        .build())
                .collect(Collectors.toList());
    }

    private int scoreFor(UUID userId, LocalDateTime since) {
        return interventionRepository.sumXpEarnedSince(userId, since) + checkinRepository.sumXpEarnedSince(userId, since);
    }

    private long findRank(List<LeaderboardEntryResponse> entries, UUID userId) {
        int index = 0;
        for (LeaderboardEntryResponse entry : entries) {
            index++;
            if (userId.equals(entry.getUserId())) {
                return index;
            }
        }
        return entries.isEmpty() ? 0 : entries.size();
    }
}
