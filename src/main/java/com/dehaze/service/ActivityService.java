package com.dehaze.service;

import com.dehaze.dto.request.CreateActivityRequest;
import com.dehaze.dto.request.UpdateActivityRequest;
import com.dehaze.dto.response.ActivityResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Activity;
import com.dehaze.repository.ActivityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityService {

    private final ActivityRepository activityRepository;

    @Transactional(readOnly = true)
    public Page<ActivityResponse> getUserActivities(UUID userId, Pageable pageable) {
        return activityRepository.findByUserIdAndIsActiveTrueOrderByDynamicRatingDesc(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivity(UUID userId, UUID activityId) {
        Activity activity = findByIdAndUser(activityId, userId);
        return mapToResponse(activity);
    }

    @Transactional
    public ActivityResponse createActivity(UUID userId, CreateActivityRequest request) {
        if (request.getDurationMin() != null && request.getDurationMax() != null
                && request.getDurationMin() > request.getDurationMax()) {
            throw new BadRequestException("Minimum duration cannot exceed maximum duration");
        }

        Activity activity = Activity.builder()
                .userId(userId)
                .name(request.getName())
                .category(request.getCategory())
                .durationMin(request.getDurationMin() != null ? request.getDurationMin() : 5)
                .durationMax(request.getDurationMax() != null ? request.getDurationMax() : 30)
                .icon(request.getIcon())
                .preferredTimeSlots(request.getPreferredTimeSlots() != null
                        ? request.getPreferredTimeSlots().toArray(new String[0])
                        : null)
                .build();

        activity = activityRepository.save(activity);
        log.info("Activity created: {} for user: {}", activity.getId(), userId);
        return mapToResponse(activity);
    }

    @Transactional
    public ActivityResponse updateActivity(UUID userId, UUID activityId, UpdateActivityRequest request) {
        Activity activity = findByIdAndUser(activityId, userId);

        if (request.getName() != null) activity.setName(request.getName());
        if (request.getCategory() != null) activity.setCategory(request.getCategory());
        if (request.getDurationMin() != null) activity.setDurationMin(request.getDurationMin());
        if (request.getDurationMax() != null) activity.setDurationMax(request.getDurationMax());
        if (request.getIcon() != null) activity.setIcon(request.getIcon());
        if (request.getPreferredTimeSlots() != null) {
            activity.setPreferredTimeSlots(request.getPreferredTimeSlots().toArray(new String[0]));
        }

        // Re-validate duration range after partial update
        if (activity.getDurationMin() > activity.getDurationMax()) {
            throw new BadRequestException("Minimum duration cannot exceed maximum duration");
        }

        activity = activityRepository.save(activity);
        log.info("Activity updated: {}", activityId);
        return mapToResponse(activity);
    }

    @Transactional
    public void deleteActivity(UUID userId, UUID activityId) {
        // Verify ownership
        findByIdAndUser(activityId, userId);
        activityRepository.softDelete(activityId, userId);
        log.info("Activity soft-deleted: {}", activityId);
    }

    // ── Helpers ──────────────────────────────────────────────

    private Activity findByIdAndUser(UUID activityId, UUID userId) {
        return activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found"));
    }

    private ActivityResponse mapToResponse(Activity activity) {
        return ActivityResponse.builder()
                .id(activity.getId())
                .name(activity.getName())
                .category(activity.getCategory())
                .durationMin(activity.getDurationMin())
                .durationMax(activity.getDurationMax())
                .icon(activity.getIcon())
                .timesCompleted(activity.getTimesCompleted())
                .timesSuggested(activity.getTimesSuggested())
                .timesSkipped(activity.getTimesSkipped())
                .dynamicRating(activity.getDynamicRating())
                .preferredTimeSlots(activity.getPreferredTimeSlots() != null
                        ? Arrays.asList(activity.getPreferredTimeSlots())
                        : null)
                .isActive(activity.getIsActive())
                .createdAt(activity.getCreatedAt())
                .build();
    }
}
