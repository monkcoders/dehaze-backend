package com.dehaze.repository;

import com.dehaze.model.AdView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdViewRepository extends JpaRepository<AdView, UUID> {

    @Query("SELECT av FROM AdView av WHERE av.userId = :userId AND av.adType = 'rewarded_video' AND av.unlockExpiresAt > :now ORDER BY av.unlockExpiresAt DESC LIMIT 1")
    Optional<AdView> findActiveAdUnlock(@Param("userId") UUID userId, @Param("now") LocalDateTime now);
}
