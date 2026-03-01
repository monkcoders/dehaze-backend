package com.dehaze.service;

import com.dehaze.dto.request.CreateFriendChallengeRequest;
import com.dehaze.dto.response.ChallengeResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Challenge;
import com.dehaze.model.User;
import com.dehaze.repository.ChallengeRepository;
import com.dehaze.repository.FriendshipRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChallengeService {

    private final ChallengeRepository challengeRepository;
    private final UserRepository userRepository;
    private final FriendshipRepository friendshipRepository;
    private final GamificationService gamificationService;

    @Transactional(readOnly = true)
    public List<ChallengeResponse> getActiveDailyChallenges(UUID userId) {
        return challengeRepository.findActiveDailyChallenges(userId, LocalDateTime.now())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ChallengeResponse> getActiveWeeklyChallenges(UUID userId) {
        return challengeRepository.findActiveWeeklyChallenges(userId, LocalDateTime.now())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ChallengeResponse> getFriendChallenges(UUID userId) {
        return challengeRepository.findFriendChallenges(userId)
                .stream()
                .map(c -> mapToResponseWithOpponent(c, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ChallengeResponse> getChallengeHistory(UUID userId, Pageable pageable) {
        return challengeRepository.findByAssignedToOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional
    public ChallengeResponse createFriendChallenge(UUID userId, CreateFriendChallengeRequest request) {
        // Verify friendship
        if (!friendshipRepository.areFriends(userId, request.getFriendId())) {
            throw new BadRequestException("You are not friends with this user");
        }

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String title = "Beat " + creator.getUsername() + "'s " + request.getChallengeType() + " challenge!";

        Challenge challenge = Challenge.builder()
                .type("friend")
                .title(title)
                .description("Challenge from " + creator.getUsername())
                .targetMetric(request.getChallengeType())
                .targetValue(request.getTargetValue())
                .xpReward(50)
                .createdBy(userId)
                .assignedTo(request.getFriendId())
                .opponentId(userId)
                .status("pending")
                .startsAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();

        challenge = challengeRepository.save(challenge);
        log.info("Friend challenge created: {} from {} to {}", challenge.getId(), userId, request.getFriendId());
        return mapToResponseWithOpponent(challenge, userId);
    }

    @Transactional
    public ChallengeResponse acceptChallenge(UUID userId, UUID challengeId) {
        Challenge challenge = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found"));

        if (!challenge.getAssignedTo().equals(userId)) {
            throw new BadRequestException("This challenge is not assigned to you");
        }
        if (!"pending".equals(challenge.getStatus())) {
            throw new BadRequestException("Challenge is not pending");
        }

        challenge.setStatus("active");
        challenge = challengeRepository.save(challenge);
        log.info("Challenge {} accepted by user {}", challengeId, userId);
        return mapToResponse(challenge);
    }

    @Transactional
    public ChallengeResponse completeChallenge(UUID userId, UUID challengeId) {
        Challenge challenge = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found"));

        if (!challenge.getAssignedTo().equals(userId)) {
            throw new BadRequestException("This challenge is not assigned to you");
        }
        if (!"active".equals(challenge.getStatus())) {
            throw new BadRequestException("Challenge is not active");
        }

        challenge.setStatus("completed");
        challenge.setCompletedAt(LocalDateTime.now());
        challenge = challengeRepository.save(challenge);

        // Award XP
        if (challenge.getXpReward() != null) {
            gamificationService.awardXp(userId, challenge.getXpReward());
        }
        gamificationService.checkAndAwardBadges(userId);

        log.info("Challenge {} completed by user {}", challengeId, userId);
        return mapToResponse(challenge);
    }

    // ── Helpers ──────────────────────────────────────────────

    private ChallengeResponse mapToResponse(Challenge challenge) {
        return ChallengeResponse.builder()
                .id(challenge.getId())
                .type(challenge.getType())
                .title(challenge.getTitle())
                .description(challenge.getDescription())
                .targetMetric(challenge.getTargetMetric())
                .targetValue(challenge.getTargetValue())
                .xpReward(challenge.getXpReward())
                .status(challenge.getStatus())
                .opponentId(challenge.getOpponentId())
                .expiresAt(challenge.getExpiresAt())
                .completedAt(challenge.getCompletedAt())
                .build();
    }

    private ChallengeResponse mapToResponseWithOpponent(Challenge challenge, UUID currentUserId) {
        ChallengeResponse response = mapToResponse(challenge);
        UUID opponentId = challenge.getOpponentId();
        if (opponentId != null && !opponentId.equals(currentUserId)) {
            userRepository.findById(opponentId)
                    .ifPresent(opponent -> response.setOpponentUsername(opponent.getUsername()));
        } else if (challenge.getCreatedBy() != null && !challenge.getCreatedBy().equals(currentUserId)) {
            userRepository.findById(challenge.getCreatedBy())
                    .ifPresent(creator -> response.setOpponentUsername(creator.getUsername()));
        }
        return response;
    }
}
