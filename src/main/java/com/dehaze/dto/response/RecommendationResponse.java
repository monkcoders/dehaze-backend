package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationResponse {
    private String taskName;
    private String taskCategory;
    private String icon;
    private Integer estimatedDurationMin;
    private Integer estimatedDurationMax;
    private String reasoning;
    private Double confidence;
    private Integer daysSinceLastDone;
    private java.util.UUID activityId;
}
