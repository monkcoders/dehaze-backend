package com.dehaze.repository;

import com.dehaze.model.UserBadge;
import com.dehaze.model.UserBadgeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserBadgeRepository extends JpaRepository<UserBadge, UserBadgeId> {

    List<UserBadge> findByUserId(UUID userId);

    boolean existsByUserIdAndBadgeId(UUID userId, UUID badgeId);

    @Query("SELECT COUNT(ub) FROM UserBadge ub WHERE ub.userId = :userId")
    long countByUserId(@Param("userId") UUID userId);
}
