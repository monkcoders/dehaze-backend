package com.dehaze.service;

import com.dehaze.config.DehazeConfig;
import com.dehaze.dto.request.LoginRequest;
import com.dehaze.dto.request.OnboardingRequest;
import com.dehaze.dto.request.RefreshTokenRequest;
import com.dehaze.dto.request.RegisterRequest;
import com.dehaze.dto.response.AuthResponse;
import com.dehaze.dto.response.UserResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.DuplicateResourceException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.exception.UnauthorizedException;
import com.dehaze.model.User;
import com.dehaze.repository.UserRepository;
import com.dehaze.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final DehazeConfig dehazeConfig;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already taken");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .trialStartDate(LocalDateTime.now())
                .subscriptionExpiry(LocalDateTime.now().plusDays(dehazeConfig.getTrial().getDurationDays()))
                .build();

        user = userRepository.save(user);
        log.info("User registered: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtTokenProvider.validateToken(token)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        String tokenType = jwtTokenProvider.getTokenType(token);
        if (!"refresh".equals(tokenType)) {
            throw new UnauthorizedException("Invalid token type");
        }

        UUID userId = jwtTokenProvider.getUserIdFromToken(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Validate single-use: compare hash of presented token with stored hash
        String tokenHash = hashToken(token);
        if (user.getRefreshTokenHash() == null || !user.getRefreshTokenHash().equals(tokenHash)) {
            // Token reuse detected — revoke by clearing stored hash
            log.warn("Refresh token reuse detected for user: {}", userId);
            userRepository.updateRefreshTokenHash(userId, null);
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapToUserResponse(user);
    }

    @Transactional
    public AuthResponse completeOnboarding(UUID userId, OnboardingRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getOnboardingComplete())) {
            throw new BadRequestException("Onboarding already completed");
        }

        user.setScrollTriggers(request.getScrollTriggers().toArray(new String[0]));
        user.setSleepStart(request.getSleepStart());
        user.setSleepEnd(request.getSleepEnd());
        user.setOfficeStart(request.getOfficeStart());
        user.setOfficeEnd(request.getOfficeEnd());

        if (request.getOfficeDays() != null) {
            user.setOfficeDays(request.getOfficeDays().toArray(new Integer[0]));
        }
        if (request.getMonitoredApps() != null) {
            user.setMonitoredApps(request.getMonitoredApps().toArray(new String[0]));
        }
        if (request.getCountry() != null) {
            user.setCountry(request.getCountry());
        }
        if (request.getCity() != null) {
            user.setCity(request.getCity());
        }

        user.setOnboardingComplete(true);
        user = userRepository.save(user);
        log.info("Onboarding completed for user: {}", userId);

        // Issue fresh tokens after onboarding so client has current tokens and server
        // stores the single-use refresh token hash.
        return buildAuthResponse(user);
    }

    // ── Helpers ──────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // Store hash of the new refresh token for single-use validation
        String refreshTokenHash = hashToken(refreshToken);
        userRepository.updateRefreshTokenHash(user.getId(), refreshTokenHash);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(mapToUserResponse(user))
                .build();
    }

    private String hashToken(String token) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    static UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .displayName(user.getUsername())
                .avatarUrl(null)
                .trialStart(user.getTrialStartDate())
                .scrollTriggers(user.getScrollTriggers() != null ? Arrays.asList(user.getScrollTriggers()) : null)
                .sleepStart(user.getSleepStart())
                .sleepEnd(user.getSleepEnd())
                .officeStart(user.getOfficeStart())
                .officeEnd(user.getOfficeEnd())
                .officeDays(user.getOfficeDays() != null ? Arrays.asList(user.getOfficeDays()) : null)
                .monitoredApps(user.getMonitoredApps() != null ? Arrays.asList(user.getMonitoredApps()) : null)
                .onboardingComplete(user.getOnboardingComplete())
                .subscriptionStatus(user.getSubscriptionStatus())
                .xp(user.getXp())
                .level(user.getLevel())
                .currentStreak(user.getCurrentStreak())
                .longestStreak(user.getLongestStreak())
                .country(user.getCountry())
                .city(user.getCity())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
