package com.dehaze.repository;

import com.dehaze.model.UsageStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsageStatRepository extends JpaRepository<UsageStat, UUID> {

    Optional<UsageStat> findByUserIdAndDate(UUID userId, LocalDate date);

    List<UsageStat> findByUserIdAndDateBetweenOrderByDateDesc(UUID userId, LocalDate start, LocalDate end);

    @Query("SELECT AVG(u.totalScreenTimeMinutes) FROM UsageStat u WHERE u.userId = :userId AND u.date BETWEEN :start AND :end")
    Optional<Double> avgScreenTimeBetween(@Param("userId") UUID userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT AVG(u.socialMediaMinutes) FROM UsageStat u WHERE u.userId = :userId AND u.date BETWEEN :start AND :end")
    Optional<Double> avgSocialMediaTimeBetween(@Param("userId") UUID userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(u.socialMediaMinutes), 0) FROM UsageStat u WHERE u.userId = :userId AND u.date BETWEEN :start AND :end")
    int sumSocialMediaMinutesBetween(@Param("userId") UUID userId, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
