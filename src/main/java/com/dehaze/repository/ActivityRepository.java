package com.dehaze.repository;

import com.dehaze.model.Activity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, UUID> {

    Page<Activity> findByUserIdAndIsActiveTrueOrderByDynamicRatingDesc(UUID userId, Pageable pageable);

    List<Activity> findByUserIdAndIsActiveTrueOrderByDynamicRatingDesc(UUID userId);

    Optional<Activity> findByIdAndUserId(UUID id, UUID userId);

    long countByUserIdAndIsActiveTrue(UUID userId);

    @Modifying
    @Query("UPDATE Activity a SET a.timesCompleted = a.timesCompleted + 1, a.consecutiveSkips = 0, a.updatedAt = CURRENT_TIMESTAMP WHERE a.id = :id")
    void incrementCompleted(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Activity a SET a.timesSkipped = a.timesSkipped + 1, a.consecutiveSkips = a.consecutiveSkips + 1, a.updatedAt = CURRENT_TIMESTAMP WHERE a.id = :id")
    void incrementSkipped(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Activity a SET a.timesSuggested = a.timesSuggested + 1, a.updatedAt = CURRENT_TIMESTAMP WHERE a.id = :id")
    void incrementSuggested(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Activity a SET a.dynamicRating = :rating, a.updatedAt = CURRENT_TIMESTAMP WHERE a.id = :id")
    void updateRating(@Param("id") UUID id, @Param("rating") double rating);

    @Modifying
    @Query("UPDATE Activity a SET a.isActive = false, a.updatedAt = CURRENT_TIMESTAMP WHERE a.id = :id AND a.userId = :userId")
    void softDelete(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("SELECT a FROM Activity a WHERE a.userId = :userId AND a.isActive = true AND a.consecutiveSkips < 3 ORDER BY a.dynamicRating DESC")
    List<Activity> findRecommendationCandidates(@Param("userId") UUID userId);

    @Query(value = "SELECT * FROM activities WHERE user_id != :userId AND is_active = true AND task_embedding IS NOT NULL ORDER BY task_embedding <=> CAST(:queryVector AS vector) LIMIT :limit", nativeQuery = true)
    List<Activity> findSimilarGlobalActivities(@Param("userId") UUID userId, @Param("queryVector") String queryVector, @Param("limit") int limit);
}
