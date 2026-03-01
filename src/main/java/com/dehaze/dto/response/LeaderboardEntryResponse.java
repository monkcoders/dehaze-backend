package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardEntryResponse {
    private Long rank;
    private UUID userId;
    private String username;
    private Integer weeklyScore;
    private Integer level;
    private Integer streak;
    private Integer badgeCount;
    private List<String> topBadgeIcons;
}
