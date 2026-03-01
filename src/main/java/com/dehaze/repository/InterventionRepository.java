package com.dehaze.repository;

import com.dehaze.model.Intervention;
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
public interface InterventionRepository extends JpaRepository<Intervention, UUID> {

    Page<Intervention> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<Intervention> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status, Pageable pageable);

    @Query("SELECT COUNT(i) FROM Intervention i WHERE i.userId = :userId AND i.status = 'completed' AND i.createdAt >= :since")
    long countCompletedSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(i) FROM Intervention i WHERE i.userId = :userId AND i.status = 'completed'")
    long countTotalCompleted(@Param("userId") UUID userId);

    @Query("SELECT COUNT(i) FROM Intervention i WHERE i.userId = :userId AND i.createdAt >= :since")
    long countSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT COALESCE(SUM(i.xpEarned), 0) FROM Intervention i WHERE i.userId = :userId AND i.createdAt >= :since")
    int sumXpEarnedSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("SELECT i FROM Intervention i WHERE i.userId = :userId AND i.status = 'completed' ORDER BY i.createdAt DESC")
    List<Intervention> findRecentCompleted(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT i FROM Intervention i WHERE i.userId = :userId AND i.status = 'skipped' ORDER BY i.createdAt DESC")
    List<Intervention> findRecentSkipped(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT COUNT(i) FROM Intervention i WHERE i.userId = :userId AND i.status = 'completed' AND i.createdAt >= :dayStart AND i.createdAt < :dayEnd")
    long countCompletedOnDay(@Param("userId") UUID userId, @Param("dayStart") LocalDateTime dayStart, @Param("dayEnd") LocalDateTime dayEnd);

    @Query("""
        SELECT CAST(i.createdAt AS DATE) as day FROM Intervention i
        WHERE i.userId = :userId AND i.status = 'completed'
        GROUP BY CAST(i.createdAt AS DATE)
        ORDER BY day DESC
        """)
    List<java.sql.Date> findCompletionDates(@Param("userId") UUID userId);

    @Query("SELECT COUNT(DISTINCT CAST(i.createdAt AS DATE)) FROM Intervention i WHERE i.userId = :userId AND i.status = 'completed' AND i.createdAt >= :since")
    long countCompletionDaysSince(@Param("userId") UUID userId, @Param("since") LocalDateTime since);

    @Query("""
        SELECT COUNT(i) FROM Intervention i
        WHERE i.userId = :userId
        AND i.status = 'completed'
        AND i.completedAt IS NOT NULL
        AND EXTRACT(HOUR FROM i.completedAt) < 7
        """)
    long countEarlyBirdCompletions(@Param("userId") UUID userId);

    @Query("""
        SELECT COUNT(i) FROM Intervention i
        WHERE i.userId = :userId
        AND i.status = 'completed'
        AND i.completedAt IS NOT NULL
        AND EXTRACT(HOUR FROM i.completedAt) >= 22
        """)
    long countNightOwlCompletions(@Param("userId") UUID userId);
}
