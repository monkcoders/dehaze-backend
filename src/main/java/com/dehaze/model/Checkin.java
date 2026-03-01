package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "checkins")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Checkin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "activity_done")
    private String activityDone;

    @Column(name = "was_productive")
    private Boolean wasProductive;

    @Column(length = 20)
    private String mood;

    @Column(name = "matched_activity_id")
    private UUID matchedActivityId;

    @Column(name = "away_session_id")
    private UUID awaySessionId;

    @Column(name = "community_tip")
    private String communityTip;

    @Column(name = "xp_earned")
    @Builder.Default
    private Integer xpEarned = 0;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
