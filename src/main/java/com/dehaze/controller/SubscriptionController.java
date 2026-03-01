package com.dehaze.controller;

import com.dehaze.dto.response.SubscriptionStatusResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/status")
    public ResponseEntity<SubscriptionStatusResponse> status(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(subscriptionService.getStatus(principal.getUserId()));
    }

    @PostMapping("/ad-view")
    public ResponseEntity<SubscriptionStatusResponse> adView(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam(defaultValue = "rewarded_video") String adType) {
        return ResponseEntity.ok(subscriptionService.recordAdView(principal.getUserId(), adType));
    }

    @PostMapping("/verify")
    public ResponseEntity<SubscriptionStatusResponse> verify(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam String provider,
            @RequestParam String transactionId,
            @RequestParam Integer amountPaise,
            @RequestParam(required = false) String receiptData) {
        return ResponseEntity.ok(subscriptionService.verifyPurchase(
                principal.getUserId(), provider, transactionId, amountPaise, receiptData));
    }
}
