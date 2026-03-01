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
public class CheckinResponse {
    private UUID id;
    private String type;
    private Integer durationMinutes;
    private String activityDone;
    private Boolean wasProductive;
    private String mood;
    private UUID awaySessionId;
    private String communityTip;
    private Integer xpEarned;
    private LocalDateTime createdAt;
}
