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
public class InterventionResponse {
    private UUID id;
    private UUID activityId;
    private String activityName;
    private String activityCategory;
    private String scrollTrigger;
    private String triggerType;
    private String triggerApp;
    private Integer scrollDurationMinutes;
    private String status;
    private Boolean wasProductive;
    private String mood;
    private Integer xpEarned;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
