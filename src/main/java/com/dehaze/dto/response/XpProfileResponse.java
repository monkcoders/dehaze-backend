package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XpProfileResponse {
    private Integer xp;
    private Integer level;
    private String levelName;
    private Integer xpToNextLevel;
    private Integer nextLevelXp;
    private List<BadgeResponse> badges;
}
