package com.dehaze.model;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class LeaderboardScoreId implements Serializable {
    private UUID userId;
    private LocalDate periodStart;
    private String periodType;
}
