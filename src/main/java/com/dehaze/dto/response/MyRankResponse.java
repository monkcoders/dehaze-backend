package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyRankResponse {
    private Long globalRank;
    private Long friendsRank;
    private Integer weeklyScore;
    private Integer monthlyScore;
}
