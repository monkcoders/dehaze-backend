package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsageComparisonResponse {
    private String vsLastWeek;
    private String vs7DayAvg;
    private Integer todayScreenTimeMinutes;
    private Double avgScreenTimeMinutes;
}
