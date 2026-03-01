package com.dehaze.repository;

import com.dehaze.model.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FriendshipRepository extends JpaRepository<Friendship, UUID> {

    @Query("SELECT f FROM Friendship f WHERE (f.userId = :userId OR f.friendId = :userId) AND f.status = 'accepted'")
    List<Friendship> findAcceptedFriendships(@Param("userId") UUID userId);

    Optional<Friendship> findByUserIdAndFriendId(UUID userId, UUID friendId);

    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END FROM Friendship f WHERE ((f.userId = :userId AND f.friendId = :friendId) OR (f.userId = :friendId AND f.friendId = :userId)) AND f.status = 'accepted'")
    boolean areFriends(@Param("userId") UUID userId, @Param("friendId") UUID friendId);

    @Query("SELECT COUNT(f) FROM Friendship f WHERE (f.userId = :userId OR f.friendId = :userId) AND f.status = 'accepted'")
    long countFriends(@Param("userId") UUID userId);
}
