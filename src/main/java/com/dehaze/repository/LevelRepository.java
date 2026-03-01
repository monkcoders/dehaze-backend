package com.dehaze.repository;

import com.dehaze.model.Level;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LevelRepository extends JpaRepository<Level, Integer> {

    @Query("SELECT l FROM Level l WHERE l.minXp <= :xp ORDER BY l.level DESC LIMIT 1")
    Optional<Level> findCurrentLevel(@Param("xp") int xp);

    @Query("SELECT l FROM Level l WHERE l.level = :currentLevel + 1")
    Optional<Level> findNextLevel(@Param("currentLevel") int currentLevel);

    List<Level> findAllByOrderByLevelAsc();
}
