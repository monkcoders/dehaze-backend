package com.dehaze.repository;

import com.dehaze.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Modifying
    @Query("UPDATE User u SET u.xp = u.xp + :amount, u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void incrementXp(@Param("userId") UUID userId, @Param("amount") int amount);

    @Modifying
    @Query("UPDATE User u SET u.level = :level, u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateLevel(@Param("userId") UUID userId, @Param("level") int level);

    @Modifying
    @Query("UPDATE User u SET u.currentStreak = :streak, u.longestStreak = GREATEST(u.longestStreak, :streak), u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateStreak(@Param("userId") UUID userId, @Param("streak") int streak);

    @Modifying
    @Query("UPDATE User u SET u.refreshTokenHash = :hash, u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateRefreshTokenHash(@Param("userId") UUID userId, @Param("hash") String hash);

    @Modifying
    @Query("UPDATE User u SET u.fcmToken = :token, u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateFcmToken(@Param("userId") UUID userId, @Param("token") String token);

    @Query("SELECT COUNT(f) FROM Friendship f WHERE f.userId = :userId AND f.status = 'accepted'")
    long countFriends(@Param("userId") UUID userId);
}
