package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XpAwardResult {
    private Integer xpAwarded;
    private Integer totalXp;
    private Boolean leveledUp;
    private Integer newLevel;
    private String newLevelName;
}
