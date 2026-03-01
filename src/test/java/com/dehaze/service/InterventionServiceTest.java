package com.dehaze.service;

import com.dehaze.dto.request.CompleteInterventionRequest;
import com.dehaze.dto.request.CreateInterventionRequest;
import com.dehaze.dto.response.InterventionResponse;
import com.dehaze.dto.response.InterventionStatsResponse;
import com.dehaze.dto.response.XpAwardResult;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Activity;
import com.dehaze.model.Intervention;
import com.dehaze.model.User;
import com.dehaze.repository.ActivityRepository;
import com.dehaze.repository.InterventionRepository;
import com.dehaze.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterventionServiceTest {

    @Mock private InterventionRepository interventionRepository;
    @Mock private ActivityRepository activityRepository;
    @Mock private UserRepository userRepository;
    @Mock private GamificationService gamificationService;

    @InjectMocks private InterventionService interventionService;

    private UUID userId;
    private UUID interventionId;
    private UUID activityId;
    private Intervention testIntervention;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        interventionId = UUID.randomUUID();
        activityId = UUID.randomUUID();

        testIntervention = Intervention.builder()
                .id(interventionId)
                .userId(userId)
                .activityId(activityId)
                .scrollTrigger("boredom")
                .triggerType("auto")
                .triggerApp("com.instagram.android")
                .scrollDurationMinutes(15)
                .status("pending")
                .xpEarned(0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("createIntervention saves and returns response")
    void create_success() {
        when(interventionRepository.save(any(Intervention.class))).thenAnswer(inv -> {
            Intervention i = inv.getArgument(0);
            i.setId(interventionId);
            return i;
        });

        CreateInterventionRequest request = CreateInterventionRequest.builder()
                .activityId(activityId)
                .scrollTrigger("boredom")
                .triggerType("auto")
                .triggerApp("com.instagram.android")
                .scrollDurationMinutes(15)
                .build();

        InterventionResponse response = interventionService.createIntervention(userId, request);

        assertThat(response.getScrollTrigger()).isEqualTo("boredom");
        assertThat(response.getTriggerType()).isEqualTo("auto");
        verify(activityRepository).incrementSuggested(activityId);
        verify(interventionRepository).save(any(Intervention.class));
    }

    @Test
    @DisplayName("completeIntervention awards base XP")
    void complete_baseXp() {
        when(interventionRepository.findById(interventionId)).thenReturn(Optional.of(testIntervention));
        Activity activity = Activity.builder().id(activityId).name("Walk").category("physical").build();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(interventionRepository.save(any(Intervention.class))).thenAnswer(inv -> inv.getArgument(0));
        when(gamificationService.awardXp(any(), anyInt())).thenReturn(
                XpAwardResult.builder().xpAwarded(15).totalXp(115).leveledUp(false).build());

        CompleteInterventionRequest request = CompleteInterventionRequest.builder()
                .wasProductive(false)
                .mood("neutral")
                .build();

        InterventionResponse response = interventionService.completeIntervention(userId, interventionId, request);

        assertThat(response.getStatus()).isEqualTo("completed");
        assertThat(response.getXpEarned()).isEqualTo(15);
        verify(gamificationService).awardXp(userId, 15);
        verify(gamificationService).updateStreak(userId);
        verify(gamificationService).checkAndAwardBadges(userId);
        verify(activityRepository).incrementCompleted(activityId);
    }

    @Test
    @DisplayName("completeIntervention awards productive bonus")
    void complete_productiveBonus() {
        when(interventionRepository.findById(interventionId)).thenReturn(Optional.of(testIntervention));
        Activity activity = Activity.builder().id(activityId).name("Walk").category("physical").build();
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(activity));
        when(interventionRepository.save(any(Intervention.class))).thenAnswer(inv -> inv.getArgument(0));
        when(gamificationService.awardXp(any(), anyInt())).thenReturn(
                XpAwardResult.builder().xpAwarded(20).totalXp(120).leveledUp(false).build());

        CompleteInterventionRequest request = CompleteInterventionRequest.builder()
                .wasProductive(true)
                .mood("good")
                .build();

        InterventionResponse response = interventionService.completeIntervention(userId, interventionId, request);

        assertThat(response.getXpEarned()).isEqualTo(20); // 15 base + 5 bonus
        verify(gamificationService).awardXp(userId, 20);
    }

    @Test
    @DisplayName("completeIntervention rejects non-pending")
    void complete_alreadyCompleted() {
        testIntervention.setStatus("completed");
        when(interventionRepository.findById(interventionId)).thenReturn(Optional.of(testIntervention));

        CompleteInterventionRequest request = CompleteInterventionRequest.builder().build();

        assertThatThrownBy(() -> interventionService.completeIntervention(userId, interventionId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already completed");
    }

    @Test
    @DisplayName("completeIntervention rejects wrong user")
    void complete_wrongUser() {
        UUID otherUser = UUID.randomUUID();
        when(interventionRepository.findById(interventionId)).thenReturn(Optional.of(testIntervention));

        CompleteInterventionRequest request = CompleteInterventionRequest.builder().build();

        assertThatThrownBy(() -> interventionService.completeIntervention(otherUser, interventionId, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("skipIntervention updates status and increments skips")
    void skip_success() {
        when(interventionRepository.findById(interventionId)).thenReturn(Optional.of(testIntervention));
        when(interventionRepository.save(any(Intervention.class))).thenAnswer(inv -> inv.getArgument(0));

        InterventionResponse response = interventionService.skipIntervention(userId, interventionId);

        assertThat(response.getStatus()).isEqualTo("skipped");
        verify(activityRepository).incrementSkipped(activityId);
    }

    @Test
    @DisplayName("getInterventions with status filter")
    void getInterventions_withFilter() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Intervention> page = new PageImpl<>(List.of(testIntervention), pageable, 1);
        when(interventionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, "pending", pageable))
                .thenReturn(page);

        Page<InterventionResponse> result = interventionService.getInterventions(userId, "pending", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getStats returns correct statistics")
    void getStats_success() {
        when(interventionRepository.countCompletedOnDay(eq(userId), any(), any())).thenReturn(3L);
        when(interventionRepository.countTotalCompleted(userId)).thenReturn(50L);
        when(interventionRepository.sumXpEarnedSince(eq(userId), any())).thenReturn(300);

        User user = User.builder().id(userId).currentStreak(7).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        InterventionStatsResponse stats = interventionService.getStats(userId);

        assertThat(stats.getCurrentStreak()).isEqualTo(7);
        assertThat(stats.getTotalInterventions()).isEqualTo(50);
    }
}
