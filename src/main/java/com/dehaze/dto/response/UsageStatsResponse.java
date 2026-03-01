package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsageStatsResponse {
    private LocalDate date;
    private Integer totalScreenTimeMinutes;
    private Integer unlockCount;
    private Integer notificationCount;
    private Integer pickupCount;
    private Integer socialMediaMinutes;
    private Integer longestSessionMinutes;
    private Map<String, Integer> hourlyBreakdown;
    private Map<String, Integer> appUsage;
}
