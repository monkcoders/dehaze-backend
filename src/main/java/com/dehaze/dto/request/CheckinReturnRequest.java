package com.dehaze.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckinReturnRequest {

    private UUID awaySessionId;
    private Integer durationMinutes;
    private String activityDone;
    private Boolean wasProductive;
    private String mood;
    private UUID matchedActivityId;
    private String communityTip;
}
