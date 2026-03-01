package com.dehaze.service;

import com.dehaze.dto.request.AddFriendRequest;
import com.dehaze.dto.response.FriendResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.DuplicateResourceException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Friendship;
import com.dehaze.model.User;
import com.dehaze.repository.FriendshipRepository;
import com.dehaze.repository.UserBadgeRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FriendService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final GamificationService gamificationService;

    @Transactional
    public FriendResponse addFriend(UUID userId, AddFriendRequest request) {
        User friend = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getUsername()));

        if (friend.getId().equals(userId)) {
            throw new BadRequestException("You cannot add yourself as a friend");
        }

        // Check if already friends (in either direction)
        if (friendshipRepository.areFriends(userId, friend.getId())) {
            throw new DuplicateResourceException("You are already friends with " + request.getUsername());
        }

        Friendship friendship = Friendship.builder()
                .userId(userId)
                .friendId(friend.getId())
                .status("accepted")
                .build();

        friendship = friendshipRepository.save(friendship);

        // Check for FRIEND_MAKER badge
        gamificationService.checkAndAwardBadges(userId);

        log.info("Friendship created between {} and {}", userId, friend.getId());
        return mapToFriendResponse(friendship, friend);
    }

    @Transactional(readOnly = true)
    public List<FriendResponse> getFriends(UUID userId) {
        List<Friendship> friendships = friendshipRepository.findAcceptedFriendships(userId);
        List<FriendResponse> responses = new ArrayList<>();

        for (Friendship f : friendships) {
            UUID friendUserId = f.getUserId().equals(userId) ? f.getFriendId() : f.getUserId();
            userRepository.findById(friendUserId).ifPresent(user -> {
                long badgeCount = userBadgeRepository.countByUserId(user.getId());
                responses.add(FriendResponse.builder()
                        .id(f.getId())
                        .friendUserId(user.getId())
                        .username(user.getUsername())
                        .level(user.getLevel())
                        .currentStreak(user.getCurrentStreak())
                        .badgeCount((int) badgeCount)
                        .build());
            });
        }

        return responses;
    }

    @Transactional
    public void removeFriend(UUID userId, UUID friendshipId) {
        Friendship friendship = friendshipRepository.findById(friendshipId)
                .orElseThrow(() -> new ResourceNotFoundException("Friendship not found"));

        if (!friendship.getUserId().equals(userId) && !friendship.getFriendId().equals(userId)) {
            throw new ResourceNotFoundException("Friendship not found");
        }

        friendshipRepository.delete(friendship);
        log.info("Friendship {} removed by user {}", friendshipId, userId);
    }

    private FriendResponse mapToFriendResponse(Friendship friendship, User friend) {
        long badgeCount = userBadgeRepository.countByUserId(friend.getId());
        return FriendResponse.builder()
                .id(friendship.getId())
                .friendUserId(friend.getId())
                .username(friend.getUsername())
                .level(friend.getLevel())
                .currentStreak(friend.getCurrentStreak())
                .badgeCount((int) badgeCount)
                .build();
    }
}
