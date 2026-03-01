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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GamificationServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private BadgeRepository badgeRepository;
    @Mock private UserBadgeRepository userBadgeRepository;
    @Mock private LevelRepository levelRepository;
    @Mock private InterventionRepository interventionRepository;
    @Mock private CheckinRepository checkinRepository;

    @InjectMocks private GamificationService gamificationService;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        testUser = User.builder()
                .id(userId)
                .username("testuser")
                .email("test@example.com")
                .xp(100)
                .level(2)
                .currentStreak(5)
                .longestStreak(10)
                .build();
    }

    // ── awardXp ─────────────────────────────────────────────

    @Test
    @DisplayName("awardXp increments XP and returns result without level-up")
    void awardXp_noLevelUp() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        Level currentLevel = Level.builder().level(2).name("Sprout").minXp(50).build();
        when(levelRepository.findCurrentLevel(115)).thenReturn(Optional.of(currentLevel));

        XpAwardResult result = gamificationService.awardXp(userId, 15);

        assertThat(result.getXpAwarded()).isEqualTo(15);
        assertThat(result.getTotalXp()).isEqualTo(115);
        assertThat(result.getLeveledUp()).isFalse();
        verify(userRepository).incrementXp(userId, 15);
        verify(userRepository, never()).updateLevel(any(), anyInt());
    }

    @Test
    @DisplayName("awardXp triggers level-up when threshold crossed")
    void awardXp_levelUp() {
        testUser.setXp(240);
        testUser.setLevel(3);
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

        Level newLevel = Level.builder().level(4).name("Sapling").minXp(250).build();
        when(levelRepository.findCurrentLevel(280)).thenReturn(Optional.of(newLevel));

        XpAwardResult result = gamificationService.awardXp(userId, 40);

        assertThat(result.getLeveledUp()).isTrue();
        assertThat(result.getNewLevel()).isEqualTo(4);
        assertThat(result.getNewLevelName()).isEqualTo("Sapling");
        verify(userRepository).updateLevel(userId, 4);
    }

    @Test
    @DisplayName("awardXp returns zero for non-positive amount")
    void awardXp_zeroAmount() {
        XpAwardResult result = gamificationService.awardXp(userId, 0);

        assertThat(result.getXpAwarded()).isEqualTo(0);
        assertThat(result.getLeveledUp()).isFalse();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("awardXp throws when user not found")
    void awardXp_userNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gamificationService.awardXp(userId, 10))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── getXpProfile ────────────────────────────────────────

    @Test
    @DisplayName("getXpProfile returns complete profile with badges")
    void getXpProfile_success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

        Level currentLevel = Level.builder().level(2).name("Sprout").minXp(50).build();
        Level nextLevel = Level.builder().level(3).name("Seedling Plus").minXp(200).build();
        when(levelRepository.findCurrentLevel(testUser.getXp())).thenReturn(Optional.of(currentLevel));
        when(levelRepository.findNextLevel(2)).thenReturn(Optional.of(nextLevel));

        Badge badge = Badge.builder().id(UUID.randomUUID()).code("FIRST_STEP").name("First Step")
                .description("Complete first intervention").icon("👣").build();
        when(badgeRepository.findAll()).thenReturn(List.of(badge));
        when(userBadgeRepository.findByUserId(userId)).thenReturn(List.of());

        XpProfileResponse profile = gamificationService.getXpProfile(userId);

        assertThat(profile.getXp()).isEqualTo(100);
        assertThat(profile.getLevel()).isEqualTo(2);
        assertThat(profile.getLevelName()).isEqualTo("Sprout");
        assertThat(profile.getXpToNextLevel()).isEqualTo(100); // 200 - 100
        assertThat(profile.getBadges()).hasSize(1);
        assertThat(profile.getBadges().get(0).getEarned()).isFalse();
    }

    @Test
    @DisplayName("getXpProfile shows earned badge with timestamp")
    void getXpProfile_earnedBadge() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

        Level currentLevel = Level.builder().level(2).name("Sprout").minXp(50).build();
        when(levelRepository.findCurrentLevel(testUser.getXp())).thenReturn(Optional.of(currentLevel));
        when(levelRepository.findNextLevel(2)).thenReturn(Optional.empty());

        UUID badgeId = UUID.randomUUID();
        Badge badge = Badge.builder().id(badgeId).code("FIRST_STEP").name("First Step")
                .description("desc").icon("👣").build();
        LocalDateTime earnedAt = LocalDateTime.now().minusDays(1);
        UserBadge userBadge = UserBadge.builder().userId(userId).badgeId(badgeId).earnedAt(earnedAt).build();

        when(badgeRepository.findAll()).thenReturn(List.of(badge));
        when(userBadgeRepository.findByUserId(userId)).thenReturn(List.of(userBadge));

        XpProfileResponse profile = gamificationService.getXpProfile(userId);

        assertThat(profile.getBadges().get(0).getEarned()).isTrue();
        assertThat(profile.getBadges().get(0).getEarnedAt()).isEqualTo(earnedAt);
        assertThat(profile.getXpToNextLevel()).isNull(); // no next level
    }

    // ── checkAndAwardBadges ─────────────────────────────────

    @Test
    @DisplayName("checkAndAwardBadges awards FIRST_STEP after 1 completion")
    void checkAndAwardBadges_firstStep() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(interventionRepository.countTotalCompleted(userId)).thenReturn(1L);
        when(interventionRepository.countEarlyBirdCompletions(userId)).thenReturn(0L);
        when(interventionRepository.countNightOwlCompletions(userId)).thenReturn(0L);
        when(userRepository.countFriends(userId)).thenReturn(0L);
        when(checkinRepository.countCommunityTips(userId)).thenReturn(0L);
        when(checkinRepository.findLongestFocusSession(userId)).thenReturn(Optional.empty());

        UUID badgeId = UUID.randomUUID();
        Badge firstStep = Badge.builder().id(badgeId).code("FIRST_STEP").xpReward(25).build();
        when(badgeRepository.findByCode("FIRST_STEP")).thenReturn(Optional.of(firstStep));
        when(userBadgeRepository.existsByUserIdAndBadgeId(userId, badgeId)).thenReturn(false);

        // Other badges should not trigger
        gamificationService.checkAndAwardBadges(userId);

        verify(userBadgeRepository).save(argThat(ub ->
                ub.getUserId().equals(userId) && ub.getBadgeId().equals(badgeId)));
        verify(userRepository).incrementXp(userId, 25);
    }

    @Test
    @DisplayName("checkAndAwardBadges skips already-earned badge")
    void checkAndAwardBadges_alreadyEarned() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(interventionRepository.countTotalCompleted(userId)).thenReturn(1L);
        when(interventionRepository.countEarlyBirdCompletions(userId)).thenReturn(0L);
        when(interventionRepository.countNightOwlCompletions(userId)).thenReturn(0L);
        when(userRepository.countFriends(userId)).thenReturn(0L);
        when(checkinRepository.countCommunityTips(userId)).thenReturn(0L);
        when(checkinRepository.findLongestFocusSession(userId)).thenReturn(Optional.empty());

        UUID badgeId = UUID.randomUUID();
        Badge firstStep = Badge.builder().id(badgeId).code("FIRST_STEP").build();
        when(badgeRepository.findByCode("FIRST_STEP")).thenReturn(Optional.of(firstStep));
        when(userBadgeRepository.existsByUserIdAndBadgeId(userId, badgeId)).thenReturn(true); // already earned

        gamificationService.checkAndAwardBadges(userId);

        verify(userBadgeRepository, never()).save(any(UserBadge.class));
    }
}
