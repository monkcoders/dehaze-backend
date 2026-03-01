package com.dehaze.service;

import com.dehaze.dto.request.CreateActivityRequest;
import com.dehaze.dto.request.UpdateActivityRequest;
import com.dehaze.dto.response.ActivityResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Activity;
import com.dehaze.repository.ActivityRepository;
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
class ActivityServiceTest {

    @Mock private ActivityRepository activityRepository;

    @InjectMocks private ActivityService activityService;

    private UUID userId;
    private UUID activityId;
    private Activity testActivity;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        activityId = UUID.randomUUID();
        testActivity = Activity.builder()
                .id(activityId)
                .userId(userId)
                .name("Go for a walk")
                .category("physical")
                .durationMin(5)
                .durationMax(30)
                .icon("\uD83C\uDFC3")
                .timesCompleted(3)
                .timesSuggested(5)
                .timesSkipped(1)
                .dynamicRating(0.65)
                .isActive(true)
                .preferredTimeSlots(new String[]{"morning", "evening"})
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("getUserActivities returns paginated activities")
    void getUserActivities_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Activity> page = new PageImpl<>(List.of(testActivity), pageable, 1);
        when(activityRepository.findByUserIdAndIsActiveTrueOrderByDynamicRatingDesc(userId, pageable))
                .thenReturn(page);

        Page<ActivityResponse> result = activityService.getUserActivities(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Go for a walk");
        assertThat(result.getContent().get(0).getPreferredTimeSlots()).containsExactly("morning", "evening");
    }

    @Test
    @DisplayName("getActivity returns single activity for owner")
    void getActivity_success() {
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.of(testActivity));

        ActivityResponse response = activityService.getActivity(userId, activityId);

        assertThat(response.getId()).isEqualTo(activityId);
        assertThat(response.getCategory()).isEqualTo("physical");
        assertThat(response.getDynamicRating()).isEqualTo(0.65);
    }

    @Test
    @DisplayName("getActivity throws for non-existent")
    void getActivity_notFound() {
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityService.getActivity(userId, activityId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Activity not found");
    }

    @Test
    @DisplayName("createActivity saves and returns response")
    void createActivity_success() {
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> {
            Activity a = inv.getArgument(0);
            a.setId(activityId);
            return a;
        });

        CreateActivityRequest request = CreateActivityRequest.builder()
                .name("Read a book")
                .category("mindfulness")
                .durationMin(10)
                .durationMax(60)
                .preferredTimeSlots(List.of("evening"))
                .build();

        ActivityResponse response = activityService.createActivity(userId, request);

        assertThat(response.getName()).isEqualTo("Read a book");
        assertThat(response.getCategory()).isEqualTo("mindfulness");
        assertThat(response.getDurationMin()).isEqualTo(10);
        assertThat(response.getDurationMax()).isEqualTo(60);
        verify(activityRepository).save(any(Activity.class));
    }

    @Test
    @DisplayName("createActivity uses defaults when durations null")
    void createActivity_defaultDurations() {
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> {
            Activity a = inv.getArgument(0);
            a.setId(activityId);
            return a;
        });

        CreateActivityRequest request = CreateActivityRequest.builder()
                .name("Stretch")
                .category("physical")
                .build();

        ActivityResponse response = activityService.createActivity(userId, request);

        assertThat(response.getDurationMin()).isEqualTo(5);
        assertThat(response.getDurationMax()).isEqualTo(30);
    }

    @Test
    @DisplayName("createActivity rejects invalid duration range")
    void createActivity_invalidDurationRange() {
        CreateActivityRequest request = CreateActivityRequest.builder()
                .name("Yoga")
                .category("physical")
                .durationMin(60)
                .durationMax(10)
                .build();

        assertThatThrownBy(() -> activityService.createActivity(userId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Minimum duration cannot exceed maximum duration");
    }

    @Test
    @DisplayName("updateActivity partial update works")
    void updateActivity_partialUpdate() {
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.of(testActivity));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateActivityRequest request = UpdateActivityRequest.builder()
                .name("Go for a jog")
                .build();

        ActivityResponse response = activityService.updateActivity(userId, activityId, request);

        assertThat(response.getName()).isEqualTo("Go for a jog");
        assertThat(response.getCategory()).isEqualTo("physical"); // unchanged
    }

    @Test
    @DisplayName("updateActivity rejects invalid duration after partial update")
    void updateActivity_invalidDurationAfterPartial() {
        Activity existing = Activity.builder()
                .id(activityId).userId(userId).name("Test").category("test")
                .durationMin(5).durationMax(10).isActive(true).build();
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.of(existing));

        UpdateActivityRequest request = UpdateActivityRequest.builder()
                .durationMin(20) // now 20 > 10 (max)
                .build();

        assertThatThrownBy(() -> activityService.updateActivity(userId, activityId, request))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("deleteActivity soft-deletes the activity")
    void deleteActivity_success() {
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.of(testActivity));

        activityService.deleteActivity(userId, activityId);

        verify(activityRepository).softDelete(activityId, userId);
    }

    @Test
    @DisplayName("deleteActivity fails for non-owner")
    void deleteActivity_notOwner() {
        when(activityRepository.findByIdAndUserId(activityId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activityService.deleteActivity(userId, activityId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
