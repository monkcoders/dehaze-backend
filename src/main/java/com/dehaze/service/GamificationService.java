package com.dehaze.service;

import com.dehaze.dto.response.BadgeResponse;
import com.dehaze.dto.response.XpAwardResult;
import com.dehaze.dto.response.XpProfileResponse;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Badge;
import com.dehaze.model.Level;
import com.dehaze.model.User;
import com.dehaze.model.UserBadge;
import com.dehaze.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamificationService {

    private final UserRepository userRepository;
    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final LevelRepository levelRepository;
    private final InterventionRepository interventionRepository;
    private final CheckinRepository checkinRepository;

    /**
     * Award XP to a user, check for level-up, and return the result.
     */
    @Transactional
    public XpAwardResult awardXp(UUID userId, int amount) {
        if (amount <= 0) {
            return XpAwardResult.builder()
                    .xpAwarded(0)
                    .totalXp(0)
                    .leveledUp(false)
                    .build();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        int oldLevel = user.getLevel();
        int newTotalXp = user.getXp() + amount;

        userRepository.incrementXp(userId, amount);

        // Check for level-up
        Optional<Level> calculatedLevel = levelRepository.findCurrentLevel(newTotalXp);
        boolean leveledUp = false;
        int newLevel = oldLevel;
        String newLevelName = null;

        if (calculatedLevel.isPresent() && calculatedLevel.get().getLevel() > oldLevel) {
            newLevel = calculatedLevel.get().getLevel();
            newLevelName = calculatedLevel.get().getName();
            leveledUp = true;
            userRepository.updateLevel(userId, newLevel);
            log.info("User {} leveled up from {} to {} ({})", userId, oldLevel, newLevel, newLevelName);
        }

        return XpAwardResult.builder()
                .xpAwarded(amount)
                .totalXp(newTotalXp)
                .leveledUp(leveledUp)
                .newLevel(leveledUp ? newLevel : null)
                .newLevelName(newLevelName)
                .build();
    }

    /**
     * Get the user's full XP profile with level info and badges.
     */
    @Transactional(readOnly = true)
    public XpProfileResponse getXpProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Level currentLevel = levelRepository.findCurrentLevel(user.getXp())
                .orElse(Level.builder().level(1).name("Seedling").minXp(0).build());

        Optional<Level> nextLevel = levelRepository.findNextLevel(currentLevel.getLevel());

        Integer xpToNext = nextLevel.map(l -> l.getMinXp() - user.getXp()).orElse(null);
        Integer nextLevelXp = nextLevel.map(Level::getMinXp).orElse(null);

        List<BadgeResponse> badges = getAllBadgesForUser(userId);

        return XpProfileResponse.builder()
                .xp(user.getXp())
                .level(user.getLevel())
                .levelName(currentLevel.getName())
                .xpToNextLevel(xpToNext)
                .nextLevelXp(nextLevelXp)
                .badges(badges)
                .build();
    }

    /**
     * Get all badges with user's earned status.
     */
    @Transactional(readOnly = true)
    public List<BadgeResponse> getAllBadgesForUser(UUID userId) {
        List<Badge> allBadges = badgeRepository.findAll();
        List<UserBadge> userBadges = userBadgeRepository.findByUserId(userId);

        List<BadgeResponse> responses = new ArrayList<>();
        for (Badge badge : allBadges) {
            Optional<UserBadge> earned = userBadges.stream()
                    .filter(ub -> ub.getBadgeId().equals(badge.getId()))
                    .findFirst();

            responses.add(BadgeResponse.builder()
                    .id(badge.getId())
                    .code(badge.getCode())
                    .name(badge.getName())
                    .description(badge.getDescription())
                    .icon(badge.getIcon())
                    .earned(earned.isPresent())
                    .earnedAt(earned.map(UserBadge::getEarnedAt).orElse(null))
                    .build());
        }
        return responses;
    }

    /**
     * Check and award badges based on user accomplishments.
     * Called after key events (intervention complete, checkin, streak update).
     */
    @Transactional
    public void checkAndAwardBadges(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        LocalDateTime epoch = LocalDateTime.of(2020, 1, 1, 0, 0);

        // FIRST_STEP: first completed intervention
        long totalCompleted = interventionRepository.countTotalCompleted(userId);
        if (totalCompleted >= 1) {
            tryAwardBadge(userId, "FIRST_STEP");
        }

        // GETTING_STARTED: 10 completed interventions
        if (totalCompleted >= 10) {
            tryAwardBadge(userId, "GETTING_STARTED");
        }

        // CENTURION: 100 completed interventions
        if (totalCompleted >= 100) {
            tryAwardBadge(userId, "CENTURION");
        }

        // STREAK_3: 3-day streak
        if (user.getCurrentStreak() >= 3) {
            tryAwardBadge(userId, "STREAK_3");
        }

        // STREAK_7: 7-day streak
        if (user.getCurrentStreak() >= 7) {
            tryAwardBadge(userId, "STREAK_7");
        }

        // STREAK_30: 30-day streak
        if (user.getCurrentStreak() >= 30) {
            tryAwardBadge(userId, "STREAK_30");
        }

        // EARLY_BIRD: 5 completions before 7 AM
        long earlyBird = interventionRepository.countEarlyBirdCompletions(userId);
        if (earlyBird >= 5) {
            tryAwardBadge(userId, "EARLY_BIRD");
        }

        // NIGHT_OWL: 5 completions after 10 PM
        long nightOwl = interventionRepository.countNightOwlCompletions(userId);
        if (nightOwl >= 5) {
            tryAwardBadge(userId, "NIGHT_OWL");
        }

        // FRIEND_MAKER: has at least 3 friends
        long friendCount = userRepository.countFriends(userId);
        if (friendCount >= 3) {
            tryAwardBadge(userId, "FRIEND_MAKER");
        }

        // COMMUNITY_HELPER: shared 10 community tips
        long tips = checkinRepository.countCommunityTips(userId);
        if (tips >= 10) {
            tryAwardBadge(userId, "COMMUNITY_HELPER");
        }

        // FOCUS_MASTER: 60+ minute focus session
        Optional<Integer> longestSession = checkinRepository.findLongestFocusSession(userId);
        if (longestSession.isPresent() && longestSession.get() >= 60) {
            tryAwardBadge(userId, "FOCUS_MASTER");
        }

        // LEVEL_10: reached level 10
        if (user.getLevel() >= 10) {
            tryAwardBadge(userId, "LEVEL_10");
        }

        // LEVEL_20: reached level 20
        if (user.getLevel() >= 20) {
            tryAwardBadge(userId, "LEVEL_20");
        }
    }

    private void tryAwardBadge(UUID userId, String badgeCode) {
        Optional<Badge> badge = badgeRepository.findByCode(badgeCode);
        if (badge.isEmpty()) {
            log.warn("Badge code not found: {}", badgeCode);
            return;
        }

        if (userBadgeRepository.existsByUserIdAndBadgeId(userId, badge.get().getId())) {
            return; // Already earned
        }

        UserBadge userBadge = UserBadge.builder()
                .userId(userId)
                .badgeId(badge.get().getId())
                .earnedAt(LocalDateTime.now())
                .build();
        userBadgeRepository.save(userBadge);

        // Award XP for badge
        if (badge.get().getXpReward() != null && badge.get().getXpReward() > 0) {
            userRepository.incrementXp(userId, badge.get().getXpReward());
        }
        log.info("Badge {} awarded to user {}", badgeCode, userId);
    }

    /**
     * Update streak for a user. Should be called daily/on intervention completion.
     */
    @Transactional
    public void updateStreak(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        java.time.LocalDate today = java.time.LocalDate.now();

        if (today.equals(user.getLastActiveDate())) {
            return; // Already active today
        }

        int newStreak;
        if (user.getLastActiveDate() != null && user.getLastActiveDate().equals(today.minusDays(1))) {
            newStreak = user.getCurrentStreak() + 1;
        } else {
            newStreak = 1;
        }

        userRepository.updateStreak(userId, newStreak);
        user.setLastActiveDate(today);
        userRepository.save(user);
    }
}
