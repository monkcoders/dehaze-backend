package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "leaderboard_scores")
@IdClass(LeaderboardScoreId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaderboardScore {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Id
    @Column(name = "period_start")
    private LocalDate periodStart;

    @Id
    @Column(name = "period_type", length = 10)
    private String periodType;

    @Column(length = 50)
    private String username;

    @Column(name = "weekly_score")
    @Builder.Default
    private Integer weeklyScore = 0;

    @Column(name = "monthly_score")
    @Builder.Default
    private Integer monthlyScore = 0;

    @Builder.Default
    private Integer level = 1;

    @Builder.Default
    private Integer streak = 0;

    @Column(name = "badge_count")
    @Builder.Default
    private Integer badgeCount = 0;

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}
