package com.dehaze.service;

import com.dehaze.dto.request.CheckinReturnRequest;
import com.dehaze.dto.response.CheckinResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Checkin;
import com.dehaze.repository.CheckinRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CheckinService {

    private static final int XP_CHECKIN_RETURN = 10;
    private static final int XP_PRODUCTIVE_BONUS = 5;

    private final CheckinRepository checkinRepository;
    private final GamificationService gamificationService;

    /**
     * Record an "away" checkin (user is stepping away from phone).
     */
    @Transactional
    public CheckinResponse recordAway(UUID userId) {
        // Ensure no pending away session
        checkinRepository.findPendingAwaySession(userId).ifPresent(existing -> {
            throw new BadRequestException("You already have an active away session");
        });

        Checkin checkin = Checkin.builder()
                .userId(userId)
                .type("away")
                .build();

        checkin = checkinRepository.save(checkin);
        log.info("Away checkin created: {} for user: {}", checkin.getId(), userId);
        return mapToResponse(checkin);
    }

    /**
     * Record a "return" checkin (user came back from doing an activity).
     */
    @Transactional
    public CheckinResponse recordReturn(UUID userId, CheckinReturnRequest request) {
        Checkin checkin = Checkin.builder()
                .userId(userId)
                .type("return")
                .awaySessionId(request.getAwaySessionId())
                .durationMinutes(request.getDurationMinutes())
                .activityDone(request.getActivityDone())
                .wasProductive(request.getWasProductive())
                .mood(request.getMood())
                .matchedActivityId(request.getMatchedActivityId())
                .communityTip(request.getCommunityTip())
                .build();

        // Calculate XP
        int xp = XP_CHECKIN_RETURN;
        if (Boolean.TRUE.equals(request.getWasProductive())) {
            xp += XP_PRODUCTIVE_BONUS;
        }
        checkin.setXpEarned(xp);

        checkin = checkinRepository.save(checkin);

        // Award XP and check badges
        gamificationService.awardXp(userId, xp);
        gamificationService.updateStreak(userId);
        gamificationService.checkAndAwardBadges(userId);

        log.info("Return checkin created: {} for user: {}, XP: {}", checkin.getId(), userId, xp);
        return mapToResponse(checkin);
    }

    @Transactional(readOnly = true)
    public Page<CheckinResponse> getCheckins(UUID userId, String type, Pageable pageable) {
        if (type != null && !type.isBlank()) {
            return checkinRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type, pageable)
                    .map(this::mapToResponse);
        }
        return checkinRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public CheckinResponse getCheckin(UUID userId, UUID checkinId) {
        Checkin checkin = checkinRepository.findByIdAndUserId(checkinId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Checkin not found"));
        return mapToResponse(checkin);
    }

    private CheckinResponse mapToResponse(Checkin checkin) {
        return CheckinResponse.builder()
                .id(checkin.getId())
                .type(checkin.getType())
                .durationMinutes(checkin.getDurationMinutes())
                .activityDone(checkin.getActivityDone())
                .wasProductive(checkin.getWasProductive())
                .mood(checkin.getMood())
                .awaySessionId(checkin.getAwaySessionId())
                .communityTip(checkin.getCommunityTip())
                .xpEarned(checkin.getXpEarned())
                .createdAt(checkin.getCreatedAt())
                .build();
    }
}
