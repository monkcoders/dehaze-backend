package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChallengeResponse {
    private UUID id;
    private String type;
    private String title;
    private String description;
    private String targetMetric;
    private Integer targetValue;
    private Integer currentProgress;
    private Integer xpReward;
    private String status;
    private UUID opponentId;
    private String opponentUsername;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
}
