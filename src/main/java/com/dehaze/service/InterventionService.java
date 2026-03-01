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
import com.dehaze.repository.ActivityRepository;
import com.dehaze.repository.InterventionRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterventionService {

    private static final int XP_PER_INTERVENTION = 15;
    private static final int XP_PRODUCTIVE_BONUS = 5;

    private final InterventionRepository interventionRepository;
    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final GamificationService gamificationService;

    @Transactional
    public InterventionResponse createIntervention(UUID userId, CreateInterventionRequest request) {
        Intervention intervention = Intervention.builder()
                .userId(userId)
                .activityId(request.getActivityId())
                .scrollTrigger(request.getScrollTrigger())
                .triggerType(request.getTriggerType() != null ? request.getTriggerType() : "manual")
                .triggerApp(request.getTriggerApp())
                .scrollDurationMinutes(request.getScrollDurationMinutes())
                .build();

        // Increment suggested count on the activity
        if (request.getActivityId() != null) {
            activityRepository.incrementSuggested(request.getActivityId());
        }

        intervention = interventionRepository.save(intervention);
        log.info("Intervention created: {} for user: {}", intervention.getId(), userId);
        return mapToResponse(intervention);
    }

    @Transactional
    public InterventionResponse completeIntervention(UUID userId, UUID interventionId, CompleteInterventionRequest request) {
        Intervention intervention = interventionRepository.findById(interventionId)
                .orElseThrow(() -> new ResourceNotFoundException("Intervention not found"));

        if (!intervention.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Intervention not found");
        }
        if (!"pending".equals(intervention.getStatus())) {
            throw new BadRequestException("Intervention is already " + intervention.getStatus());
        }

        intervention.setStatus("completed");
        intervention.setCompletedAt(LocalDateTime.now());
        intervention.setWasProductive(request.getWasProductive());
        intervention.setMood(request.getMood());

        // Calculate XP
        int xp = XP_PER_INTERVENTION;
        if (Boolean.TRUE.equals(request.getWasProductive())) {
            xp += XP_PRODUCTIVE_BONUS;
        }
        intervention.setXpEarned(xp);

        intervention = interventionRepository.save(intervention);

        // Update activity stats
        if (intervention.getActivityId() != null) {
            activityRepository.incrementCompleted(intervention.getActivityId());
        }

        // Award XP, update streak, check badges
        gamificationService.awardXp(userId, xp);
        gamificationService.updateStreak(userId);
        gamificationService.checkAndAwardBadges(userId);

        log.info("Intervention {} completed by user {}, XP earned: {}", interventionId, userId, xp);
        return mapToResponse(intervention);
    }

    @Transactional
    public InterventionResponse skipIntervention(UUID userId, UUID interventionId) {
        Intervention intervention = interventionRepository.findById(interventionId)
                .orElseThrow(() -> new ResourceNotFoundException("Intervention not found"));

        if (!intervention.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Intervention not found");
        }
        if (!"pending".equals(intervention.getStatus())) {
            throw new BadRequestException("Intervention is already " + intervention.getStatus());
        }

        intervention.setStatus("skipped");
        intervention = interventionRepository.save(intervention);

        // Update activity skip stats
        if (intervention.getActivityId() != null) {
            activityRepository.incrementSkipped(intervention.getActivityId());
        }

        log.info("Intervention {} skipped by user {}", interventionId, userId);
        return mapToResponse(intervention);
    }

    @Transactional(readOnly = true)
    public Page<InterventionResponse> getInterventions(UUID userId, String status, Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return interventionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable)
                    .map(this::mapToResponse);
        }
        return interventionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public InterventionStatsResponse getStats(UUID userId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();

        long todayCompleted = interventionRepository.countCompletedOnDay(userId, todayStart, todayEnd);
        long totalInterventions = interventionRepository.countTotalCompleted(userId);
        int todayXp = interventionRepository.sumXpEarnedSince(userId, todayStart);
        int weeklyScore = interventionRepository.sumXpEarnedSince(userId, weekStart);

        // Get user's current streak
        var user = userRepository.findById(userId).orElse(null);
        int currentStreak = user != null ? user.getCurrentStreak() : 0;

        return InterventionStatsResponse.builder()
                .currentStreak(currentStreak)
                .todayCompleted(todayCompleted)
                .weeklyScore(weeklyScore)
                .totalInterventions(totalInterventions)
                .todayXp(todayXp)
                .build();
    }

    // ── Helpers ──────────────────────────────────────────────

    private InterventionResponse mapToResponse(Intervention intervention) {
        String activityName = null;
        String activityCategory = null;

        if (intervention.getActivityId() != null) {
            Optional<Activity> activity = activityRepository.findById(intervention.getActivityId());
            if (activity.isPresent()) {
                activityName = activity.get().getName();
                activityCategory = activity.get().getCategory();
            }
        }

        return InterventionResponse.builder()
                .id(intervention.getId())
                .activityId(intervention.getActivityId())
                .activityName(activityName)
                .activityCategory(activityCategory)
                .scrollTrigger(intervention.getScrollTrigger())
                .triggerType(intervention.getTriggerType())
                .triggerApp(intervention.getTriggerApp())
                .scrollDurationMinutes(intervention.getScrollDurationMinutes())
                .status(intervention.getStatus())
                .wasProductive(intervention.getWasProductive())
                .mood(intervention.getMood())
                .xpEarned(intervention.getXpEarned())
                .completedAt(intervention.getCompletedAt())
                .createdAt(intervention.getCreatedAt())
                .build();
    }
}
