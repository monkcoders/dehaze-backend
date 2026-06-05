package com.dehaze.service;

import com.dehaze.config.DehazeConfig;
import com.dehaze.dto.response.GiveawayThresholdResponse;
import com.dehaze.dto.response.SubscriptionStatusResponse;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.AdView;
import com.dehaze.model.SubscriptionTransaction;
import com.dehaze.model.User;
import com.dehaze.repository.AdViewRepository;
import com.dehaze.repository.SubscriptionTransactionRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionService {

    private final UserRepository userRepository;
    private final SubscriptionTransactionRepository transactionRepository;
    private final AdViewRepository adViewRepository;
    private final DehazeConfig dehazeConfig;

    @Transactional(readOnly = true)
    public SubscriptionStatusResponse getStatus(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Integer trialDaysLeft = null;
        if ("trial".equals(user.getSubscriptionStatus()) && user.getSubscriptionExpiry() != null) {
            long daysLeft = ChronoUnit.DAYS.between(LocalDateTime.now(), user.getSubscriptionExpiry());
            trialDaysLeft = (int) Math.max(0, daysLeft);
        }

        boolean hasActiveAdUnlock = adViewRepository
                .findActiveAdUnlock(userId, LocalDateTime.now())
                .isPresent();

        return SubscriptionStatusResponse.builder()
                .status(user.getSubscriptionStatus())
                .expiresAt(user.getSubscriptionExpiry())
                .trialDaysLeft(trialDaysLeft)
                .isEligibleForGiveaway(checkGiveawayEligibility(user))
                .hasActiveAdUnlock(hasActiveAdUnlock)
                .build();
    }

    @Transactional
    public SubscriptionStatusResponse recordAdView(UUID userId, String adType) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AdView adView = AdView.builder()
                .userId(userId)
                .adType(adType)
                .viewedAt(LocalDateTime.now())
                .build();

        if ("rewarded_video".equals(adType)) {
            adView.setUnlockExpiresAt(LocalDateTime.now().plusHours(24));
        }

        adViewRepository.save(adView);
        log.info("Ad view recorded for user {}: type={}", userId, adType);

        return getStatus(userId);
    }

    @Transactional(readOnly = true)
    public GiveawayThresholdResponse getGiveawayThreshold(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return GiveawayThresholdResponse.builder()
                .currentThreshold(dehazeConfig.getGiveaway().getPercentileThreshold())
                .userScore(user.getXp())
                .isEligible(checkGiveawayEligibility(user))
                .build();
    }

    @Transactional
    public SubscriptionStatusResponse verifyPurchase(UUID userId, String provider, String transactionId,
                                                      Integer amountPaise, String receiptData) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Check for duplicate transaction
        transactionRepository.findByTransactionId(transactionId).ifPresent(existing -> {
            throw new BadRequestException("Transaction already processed");
        });

        SubscriptionTransaction transaction = SubscriptionTransaction.builder()
                .userId(userId)
                .provider(provider)
                .transactionId(transactionId)
                .amountPaise(amountPaise)
                .status("verified")
                .periodStart(LocalDateTime.now())
                .periodEnd(LocalDateTime.now().plusMonths(1))
                .receiptData(receiptData)
                .build();

        transactionRepository.save(transaction);

        // Update user subscription
        user.setSubscriptionStatus("premium");
        user.setSubscriptionExpiry(transaction.getPeriodEnd());
        userRepository.save(user);

        log.info("Subscription activated for user: {}, provider: {}", userId, provider);
        return getStatus(userId);
    }

    private boolean checkGiveawayEligibility(User user) {
        // Giveaway eligibility: user must be in top percentile of engagement
        // Simplified: check if user has enough XP and active streak
        return user.getXp() >= 500 && user.getCurrentStreak() >= 7;
    }
}
