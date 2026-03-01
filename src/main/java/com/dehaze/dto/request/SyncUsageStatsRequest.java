package com.dehaze.dto.request;

import jakarta.validation.constraints.NotNull;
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
public class SyncUsageStatsRequest {

    @NotNull(message = "Date is required")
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
