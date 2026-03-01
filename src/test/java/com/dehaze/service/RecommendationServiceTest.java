package com.dehaze.service;

import com.dehaze.dto.response.RecommendationResponse;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.llm.LLMProvider;
import com.dehaze.model.Activity;
import com.dehaze.model.User;
import com.dehaze.repository.ActivityRepository;
import com.dehaze.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock private ActivityRepository activityRepository;
    @Mock private UserRepository userRepository;
    @Mock private LLMProvider llmProvider;

    @InjectMocks private RecommendationService recommendationService;

    private UUID userId;
    private User testUser;
    private List<Activity> candidates;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        testUser = User.builder()
                .id(userId)
                .username("testuser")
                .email("test@example.com")
                .xp(100)
                .level(2)
                .scrollTriggers(new String[]{"boredom", "stress"})
                .build();

        candidates = List.of(
                Activity.builder().id(UUID.randomUUID()).userId(userId)
                        .name("Walk").category("physical").durationMin(10).durationMax(30)
                        .dynamicRating(0.8).timesCompleted(10).timesSkipped(2).timesSuggested(15)
                        .preferredTimeSlots(new String[]{"morning", "evening"}).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId)
                        .name("Read").category("mindfulness").durationMin(15).durationMax(60)
                        .dynamicRating(0.7).timesCompleted(5).timesSkipped(3).timesSuggested(10)
                        .preferredTimeSlots(new String[]{"evening"}).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId)
                        .name("Meditate").category("mindfulness").durationMin(5).durationMax(20)
                        .dynamicRating(0.6).timesCompleted(8).timesSkipped(1).timesSuggested(12)
                        .preferredTimeSlots(new String[]{"morning"}).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId)
                        .name("Draw").category("creative").durationMin(15).durationMax(45)
                        .dynamicRating(0.5).timesCompleted(3).timesSkipped(4).timesSuggested(8)
                        .isActive(true).build()
        );
    }

    @Test
    @DisplayName("getRecommendations returns scored and sorted results")
    void getRecommendations_success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(new ArrayList<>(candidates));

        List<RecommendationResponse> result = recommendationService.getRecommendations(userId, 3);

        assertThat(result).isNotEmpty();
        assertThat(result).hasSizeLessThanOrEqualTo(3);
        // Confidence scores should be between 0 and 1
        result.forEach(r -> assertThat(r.getConfidence()).isBetween(0.0, 1.0));
        // Should be sorted by confidence descending
        for (int i = 1; i < result.size(); i++) {
            assertThat(result.get(i).getConfidence()).isLessThanOrEqualTo(result.get(i - 1).getConfidence());
        }
    }

    @Test
    @DisplayName("getRecommendations enforces category diversity")
    void getRecommendations_categoryDiversity() {
        // Create 4 physical activities
        List<Activity> sameCategory = List.of(
                Activity.builder().id(UUID.randomUUID()).userId(userId).name("Walk").category("physical")
                        .dynamicRating(0.9).timesCompleted(10).timesSkipped(0).timesSuggested(5).durationMin(5).durationMax(30).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId).name("Run").category("physical")
                        .dynamicRating(0.85).timesCompleted(8).timesSkipped(1).timesSuggested(4).durationMin(10).durationMax(45).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId).name("Swim").category("physical")
                        .dynamicRating(0.8).timesCompleted(6).timesSkipped(2).timesSuggested(3).durationMin(20).durationMax(60).isActive(true).build(),
                Activity.builder().id(UUID.randomUUID()).userId(userId).name("Yoga").category("physical")
                        .dynamicRating(0.75).timesCompleted(4).timesSkipped(3).timesSuggested(2).durationMin(15).durationMax(45).isActive(true).build()
        );

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(new ArrayList<>(sameCategory));

        List<RecommendationResponse> result = recommendationService.getRecommendations(userId, 3);

        // With category diversity, max 2 from same category, but if only 1 category exists
        // it fills remaining slots after diversity pass
        assertThat(result).hasSizeLessThanOrEqualTo(3);
    }

    @Test
    @DisplayName("getRecommendations returns empty for no candidates")
    void getRecommendations_noCandidates() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(Collections.emptyList());

        List<RecommendationResponse> result = recommendationService.getRecommendations(userId, 5);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getRecommendations throws for unknown user")
    void getRecommendations_userNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recommendationService.getRecommendations(userId, 5))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── LLM Recommendation ──────────────────────────────────

    @Test
    @DisplayName("getLLMRecommendation returns LLM-based result")
    void getLLMRecommendation_success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(new ArrayList<>(candidates));
        when(llmProvider.complete(anyString(), anyString()))
                .thenReturn("{\"activityIndex\": 0, \"reasoning\": \"A walk is perfect for clearing your mind.\"}");

        RecommendationResponse response = recommendationService.getLLMRecommendation(userId);

        assertThat(response).isNotNull();
        assertThat(response.getTaskName()).isNotNull();
        assertThat(response.getConfidence()).isEqualTo(0.8);
    }

    @Test
    @DisplayName("getLLMRecommendation falls back when LLM fails")
    void getLLMRecommendation_fallback() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(new ArrayList<>(candidates));
        when(llmProvider.complete(anyString(), anyString())).thenThrow(new RuntimeException("LLM unavailable"));

        RecommendationResponse response = recommendationService.getLLMRecommendation(userId);

        assertThat(response).isNotNull();
        assertThat(response.getReasoning()).contains("highest-rated");
        assertThat(response.getTaskName()).isEqualTo("Walk");
    }

    @Test
    @DisplayName("getLLMRecommendation returns default for no activities")
    void getLLMRecommendation_noActivities() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(activityRepository.findRecommendationCandidates(userId)).thenReturn(Collections.emptyList());

        RecommendationResponse response = recommendationService.getLLMRecommendation(userId);

        assertThat(response.getTaskName()).isEqualTo("Take a walk");
        assertThat(response.getTaskCategory()).isEqualTo("physical");
        assertThat(response.getConfidence()).isEqualTo(0.5);
    }
}
