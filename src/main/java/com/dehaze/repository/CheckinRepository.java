package com.dehaze.repository;

import com.dehaze.model.Checkin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CheckinRepository extends JpaRepository<Checkin, UUID> {

    Page<Checkin> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<Checkin> findByIdAndUserId(UUID id, UUID userId);

    @Query("SELECT c FROM Checkin c WHERE c.userId = :userId AND c.type = 'away' AND c.awaySessionId IS NULL ORDER BY c.createdAt DESC")
    Optional<Checkin> findPendingAwaySession(@Param("userId") UUID userId);

    @Query("SELECT COUNT(c) FROM Checkin c WHERE c.userId = :userId AND c.type = 'return' AND c.wasProductive = true AND c.createdAt >= :since")
    long countProductiveCheckinsSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

        @Query("SELECT COALESCE(SUM(c.xpEarned), 0) FROM Checkin c WHERE c.userId = :userId AND c.type = 'return' AND c.createdAt >= :since")
        int sumXpEarnedSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT COALESCE(SUM(c.durationMinutes), 0) FROM Checkin c WHERE c.userId = :userId AND c.type = 'return' AND c.createdAt >= :since")
    int sumFocusMinutesSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT MAX(c.durationMinutes) FROM Checkin c WHERE c.userId = :userId AND c.type = 'return'")
    Optional<Integer> findLongestFocusSession(@Param("userId") UUID userId);

    @Query("SELECT COUNT(c) FROM Checkin c WHERE c.userId = :userId AND c.communityTip IS NOT NULL")
    long countCommunityTips(@Param("userId") UUID userId);

    Page<Checkin> findByUserIdAndTypeOrderByCreatedAtDesc(UUID userId, String type, Pageable pageable);
}
