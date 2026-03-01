package com.dehaze.service;

import com.dehaze.dto.request.SyncUsageStatsRequest;
import com.dehaze.dto.response.UsageComparisonResponse;
import com.dehaze.dto.response.UsageStatsResponse;
import com.dehaze.model.UsageStat;
import com.dehaze.repository.UsageStatRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UsageStatsService {

    private final UsageStatRepository usageStatRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public UsageStatsResponse syncStats(UUID userId, SyncUsageStatsRequest request) {
        Optional<UsageStat> existing = usageStatRepository.findByUserIdAndDate(userId, request.getDate());

        UsageStat stat;
        if (existing.isPresent()) {
            stat = existing.get();
        } else {
            stat = UsageStat.builder()
                    .userId(userId)
                    .date(request.getDate())
                    .build();
        }

        if (request.getTotalScreenTimeMinutes() != null) stat.setTotalScreenTimeMinutes(request.getTotalScreenTimeMinutes());
        if (request.getUnlockCount() != null) stat.setUnlockCount(request.getUnlockCount());
        if (request.getNotificationCount() != null) stat.setNotificationCount(request.getNotificationCount());
        if (request.getPickupCount() != null) stat.setPickupCount(request.getPickupCount());
        if (request.getSocialMediaMinutes() != null) stat.setSocialMediaMinutes(request.getSocialMediaMinutes());
        if (request.getLongestSessionMinutes() != null) stat.setLongestSessionMinutes(request.getLongestSessionMinutes());
        if (request.getHourlyBreakdown() != null) stat.setHourlyBreakdown(toJson(request.getHourlyBreakdown()));
        if (request.getAppUsage() != null) stat.setAppUsage(toJson(request.getAppUsage()));

        stat.setSynced(true);
        stat = usageStatRepository.save(stat);

        log.info("Usage stats synced for user {} on {}", userId, request.getDate());
        return mapToResponse(stat);
    }

    @Transactional(readOnly = true)
    public List<UsageStatsResponse> getStats(UUID userId, LocalDate start, LocalDate end) {
        return usageStatRepository.findByUserIdAndDateBetweenOrderByDateDesc(userId, start, end)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UsageStatsResponse getTodayStats(UUID userId) {
        return usageStatRepository.findByUserIdAndDate(userId, LocalDate.now())
                .map(this::mapToResponse)
                .orElse(UsageStatsResponse.builder()
                        .date(LocalDate.now())
                        .totalScreenTimeMinutes(0)
                        .unlockCount(0)
                        .notificationCount(0)
                        .pickupCount(0)
                        .socialMediaMinutes(0)
                        .longestSessionMinutes(0)
                        .build());
    }

    @Transactional(readOnly = true)
    public UsageComparisonResponse getComparison(UUID userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(7);
        LocalDate twoWeeksAgo = today.minusDays(14);

        Optional<UsageStat> todayStat = usageStatRepository.findByUserIdAndDate(userId, today);
        int todayScreenTime = todayStat.map(UsageStat::getTotalScreenTimeMinutes).orElse(0);

        Optional<Double> avg7Day = usageStatRepository.avgScreenTimeBetween(userId, weekAgo, today.minusDays(1));
        Optional<Double> avgPrevWeek = usageStatRepository.avgScreenTimeBetween(userId, twoWeeksAgo, weekAgo.minusDays(1));

        double avgScreen = avg7Day.orElse(0.0);
        double prevScreen = avgPrevWeek.orElse(0.0);

        String vsLastWeek;
        if (prevScreen == 0) {
            vsLastWeek = "N/A";
        } else {
            double change = ((avgScreen - prevScreen) / prevScreen) * 100;
            vsLastWeek = String.format("%+.0f%%", change);
        }

        String vs7DayAvg;
        if (avgScreen == 0) {
            vs7DayAvg = "N/A";
        } else {
            double change = ((todayScreenTime - avgScreen) / avgScreen) * 100;
            vs7DayAvg = String.format("%+.0f%%", change);
        }

        return UsageComparisonResponse.builder()
                .todayScreenTimeMinutes(todayScreenTime)
                .avgScreenTimeMinutes(avgScreen)
                .vsLastWeek(vsLastWeek)
                .vs7DayAvg(vs7DayAvg)
                .build();
    }

    // ── Helpers ──────────────────────────────────────────────

    private UsageStatsResponse mapToResponse(UsageStat stat) {
        return UsageStatsResponse.builder()
                .date(stat.getDate())
                .totalScreenTimeMinutes(stat.getTotalScreenTimeMinutes())
                .unlockCount(stat.getUnlockCount())
                .notificationCount(stat.getNotificationCount())
                .pickupCount(stat.getPickupCount())
                .socialMediaMinutes(stat.getSocialMediaMinutes())
                .longestSessionMinutes(stat.getLongestSessionMinutes())
                .hourlyBreakdown(fromJson(stat.getHourlyBreakdown()))
                .appUsage(fromJson(stat.getAppUsage()))
                .build();
    }

    private String toJson(Map<String, Integer> map) {
        if (map == null) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize map to JSON", e);
            return null;
        }
    }

    private Map<String, Integer> fromJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize JSON to map", e);
            return null;
        }
    }
}
