package com.dehaze.service;

import com.dehaze.dto.request.SyncUsageStatsRequest;
import com.dehaze.dto.response.UsageComparisonResponse;
import com.dehaze.dto.response.UsageStatsResponse;
import com.dehaze.model.UsageStat;
import com.dehaze.repository.UsageStatRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsageStatsServiceTest {

    @Mock private UsageStatRepository usageStatRepository;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks private UsageStatsService usageStatsService;

    private UUID userId;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        today = LocalDate.now();
    }

    @Test
    @DisplayName("syncStats creates new stat record")
    void syncStats_newRecord() {
        when(usageStatRepository.findByUserIdAndDate(userId, today)).thenReturn(Optional.empty());
        when(usageStatRepository.save(any(UsageStat.class))).thenAnswer(inv -> inv.getArgument(0));

        SyncUsageStatsRequest request = SyncUsageStatsRequest.builder()
                .date(today)
                .totalScreenTimeMinutes(180)
                .unlockCount(45)
                .notificationCount(120)
                .pickupCount(30)
                .socialMediaMinutes(90)
                .longestSessionMinutes(25)
                .hourlyBreakdown(Map.of("09", 15, "10", 20))
                .build();

        UsageStatsResponse response = usageStatsService.syncStats(userId, request);

        assertThat(response.getTotalScreenTimeMinutes()).isEqualTo(180);
        assertThat(response.getUnlockCount()).isEqualTo(45);
        assertThat(response.getSocialMediaMinutes()).isEqualTo(90);
        assertThat(response.getHourlyBreakdown()).containsEntry("09", 15);
        verify(usageStatRepository).save(any(UsageStat.class));
    }

    @Test
    @DisplayName("syncStats updates existing stat record")
    void syncStats_existingRecord() {
        UsageStat existing = UsageStat.builder()
                .userId(userId).date(today)
                .totalScreenTimeMinutes(100).unlockCount(20)
                .build();
        when(usageStatRepository.findByUserIdAndDate(userId, today)).thenReturn(Optional.of(existing));
        when(usageStatRepository.save(any(UsageStat.class))).thenAnswer(inv -> inv.getArgument(0));

        SyncUsageStatsRequest request = SyncUsageStatsRequest.builder()
                .date(today)
                .totalScreenTimeMinutes(200)
                .build();

        UsageStatsResponse response = usageStatsService.syncStats(userId, request);

        assertThat(response.getTotalScreenTimeMinutes()).isEqualTo(200);
        // unlock count should remain from existing
        assertThat(response.getUnlockCount()).isEqualTo(20);
    }

    @Test
    @DisplayName("getStats returns date-ranged stats")
    void getStats_dateRange() {
        LocalDate start = today.minusDays(7);
        UsageStat stat = UsageStat.builder()
                .userId(userId).date(today)
                .totalScreenTimeMinutes(150).unlockCount(35)
                .build();
        when(usageStatRepository.findByUserIdAndDateBetweenOrderByDateDesc(userId, start, today))
                .thenReturn(List.of(stat));

        List<UsageStatsResponse> result = usageStatsService.getStats(userId, start, today);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTotalScreenTimeMinutes()).isEqualTo(150);
    }

    @Test
    @DisplayName("getTodayStats returns current stats or defaults")
    void getTodayStats_noData() {
        when(usageStatRepository.findByUserIdAndDate(userId, today)).thenReturn(Optional.empty());

        UsageStatsResponse response = usageStatsService.getTodayStats(userId);

        assertThat(response.getDate()).isEqualTo(today);
        assertThat(response.getTotalScreenTimeMinutes()).isEqualTo(0);
        assertThat(response.getUnlockCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("getComparison calculates percentage changes correctly")
    void getComparison_withData() {
        UsageStat todayStat = UsageStat.builder()
                .userId(userId).date(today).totalScreenTimeMinutes(120).build();
        when(usageStatRepository.findByUserIdAndDate(userId, today)).thenReturn(Optional.of(todayStat));

        // 7-day average = 150 min
        when(usageStatRepository.avgScreenTimeBetween(eq(userId), any(), any()))
                .thenReturn(Optional.of(150.0))  // avg this week
                .thenReturn(Optional.of(200.0));  // avg prev week

        UsageComparisonResponse comparison = usageStatsService.getComparison(userId);

        assertThat(comparison.getTodayScreenTimeMinutes()).isEqualTo(120);
        assertThat(comparison.getAvgScreenTimeMinutes()).isEqualTo(150.0);
        // vs last week: (150 - 200) / 200 * 100 = -25%
        assertThat(comparison.getVsLastWeek()).isEqualTo("-25%");
        // vs 7-day avg: (120 - 150) / 150 * 100 = -20%
        assertThat(comparison.getVs7DayAvg()).isEqualTo("-20%");
    }

    @Test
    @DisplayName("getComparison shows N/A when no historical data")
    void getComparison_noHistorical() {
        when(usageStatRepository.findByUserIdAndDate(userId, today)).thenReturn(Optional.empty());
        when(usageStatRepository.avgScreenTimeBetween(eq(userId), any(), any()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        UsageComparisonResponse comparison = usageStatsService.getComparison(userId);

        assertThat(comparison.getVsLastWeek()).isEqualTo("N/A");
        assertThat(comparison.getVs7DayAvg()).isEqualTo("N/A");
    }
}
