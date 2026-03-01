package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterventionStatsResponse {
    private Integer currentStreak;
    private Long todayCompleted;
    private Integer weeklyScore;
    private Long totalInterventions;
    private Integer todayXp;
}
