package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "usage_stats", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "date"}))
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsageStat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "total_screen_time_minutes")
    @Builder.Default
    private Integer totalScreenTimeMinutes = 0;

    @Column(name = "unlock_count")
    @Builder.Default
    private Integer unlockCount = 0;

    @Column(name = "notification_count")
    @Builder.Default
    private Integer notificationCount = 0;

    @Column(name = "pickup_count")
    @Builder.Default
    private Integer pickupCount = 0;

    @Column(name = "social_media_minutes")
    @Builder.Default
    private Integer socialMediaMinutes = 0;

    @Column(name = "longest_session_minutes")
    @Builder.Default
    private Integer longestSessionMinutes = 0;

    @Column(name = "hourly_breakdown", columnDefinition = "JSONB")
    private String hourlyBreakdown;

    @Column(name = "app_usage", columnDefinition = "JSONB")
    private String appUsage;

    @Builder.Default
    private Boolean synced = false;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
