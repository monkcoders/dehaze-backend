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
public class CreateInterventionRequest {

    private UUID activityId;
    private String scrollTrigger;
    private String triggerType;
    private String triggerApp;
    private Integer scrollDurationMinutes;
}
