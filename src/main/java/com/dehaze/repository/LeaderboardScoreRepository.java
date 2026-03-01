package com.dehaze.repository;

import com.dehaze.model.LeaderboardScore;
import com.dehaze.model.LeaderboardScoreId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LeaderboardScoreRepository extends JpaRepository<LeaderboardScore, LeaderboardScoreId> {

    Page<LeaderboardScore> findByPeriodTypeAndPeriodStartOrderByWeeklyScoreDesc(String periodType, LocalDate periodStart, Pageable pageable);

    @Query("""
        SELECT ls FROM LeaderboardScore ls
        WHERE ls.periodType = :periodType AND ls.periodStart = :periodStart
        AND ls.userId IN :userIds
        ORDER BY ls.weeklyScore DESC
        """)
    List<LeaderboardScore> findByPeriodAndUserIds(@Param("periodType") String periodType, @Param("periodStart") LocalDate periodStart, @Param("userIds") List<UUID> userIds);

    @Query(value = """
        SELECT COUNT(*) + 1 FROM leaderboard_scores
        WHERE period_type = :periodType AND period_start = :periodStart AND weekly_score > :score
        """, nativeQuery = true)
    long calculateRank(@Param("periodType") String periodType, @Param("periodStart") LocalDate periodStart, @Param("score") int score);

    Optional<LeaderboardScore> findByUserIdAndPeriodTypeAndPeriodStart(UUID userId, String periodType, LocalDate periodStart);
}
