package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "scroll_triggers", columnDefinition = "TEXT[]")
    private String[] scrollTriggers;

    @Column(name = "sleep_start")
    private LocalTime sleepStart;

    @Column(name = "sleep_end")
    private LocalTime sleepEnd;

    @Column(name = "office_start")
    private LocalTime officeStart;

    @Column(name = "office_end")
    private LocalTime officeEnd;

    @Column(name = "office_days", columnDefinition = "INT[]")
    private Integer[] officeDays;

    @Column(name = "monitored_apps", columnDefinition = "TEXT[]")
    private String[] monitoredApps;

    @Column(name = "onboarding_complete")
    @Builder.Default
    private Boolean onboardingComplete = false;

    @Column(name = "subscription_status", length = 20)
    @Builder.Default
    private String subscriptionStatus = "trial";

    @Column(name = "trial_start_date")
    private LocalDateTime trialStartDate;

    @Column(name = "subscription_expiry")
    private LocalDateTime subscriptionExpiry;

    @Builder.Default
    private Integer xp = 0;

    @Builder.Default
    private Integer level = 1;

    @Column(name = "current_streak")
    @Builder.Default
    private Integer currentStreak = 0;

    @Column(name = "longest_streak")
    @Builder.Default
    private Integer longestStreak = 0;

    @Column(name = "last_active_date")
    private LocalDate lastActiveDate;

    @Column(name = "profile_embedding", columnDefinition = "vector(1536)")
    private float[] profileEmbedding;

    @Column(length = 100)
    private String country;

    @Column(length = 100)
    private String city;

    @Column(name = "fcm_token")
    private String fcmToken;

    @Column(name = "refresh_token_hash")
    private String refreshTokenHash;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
