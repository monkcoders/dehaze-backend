package com.dehaze.repository;

import com.dehaze.model.Challenge;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ChallengeRepository extends JpaRepository<Challenge, UUID> {

    List<Challenge> findByAssignedToAndStatusAndType(UUID assignedTo, String status, String type);

    List<Challenge> findByAssignedToAndStatus(UUID assignedTo, String status);

    Page<Challenge> findByAssignedToOrderByCreatedAtDesc(UUID assignedTo, Pageable pageable);

    @Query("SELECT c FROM Challenge c WHERE c.assignedTo = :userId AND c.type = 'daily' AND c.status = 'active' AND c.expiresAt > :now")
    List<Challenge> findActiveDailyChallenges(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

    @Query("SELECT c FROM Challenge c WHERE c.assignedTo = :userId AND c.type = 'weekly' AND c.status = 'active' AND c.expiresAt > :now")
    List<Challenge> findActiveWeeklyChallenges(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

    @Query("SELECT c FROM Challenge c WHERE (c.assignedTo = :userId OR c.opponentId = :userId) AND c.type = 'friend' AND c.status IN ('active', 'pending')")
    List<Challenge> findFriendChallenges(@Param("userId") UUID userId);

    @Query("SELECT COUNT(c) FROM Challenge c WHERE c.assignedTo = :userId AND c.status = 'completed' AND c.type = 'daily' AND c.completedAt >= :since")
    long countCompletedDailySince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(c) FROM Challenge c WHERE c.assignedTo = :userId AND c.status = 'completed' AND c.type = 'weekly' AND c.completedAt >= :since")
    long countCompletedWeeklySince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);
}
