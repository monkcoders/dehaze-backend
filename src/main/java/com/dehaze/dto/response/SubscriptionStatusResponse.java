package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionStatusResponse {
    private String status;
    private LocalDateTime expiresAt;
    private Integer trialDaysLeft;
    private Boolean isEligibleForGiveaway;
    private Boolean hasActiveAdUnlock;
}
