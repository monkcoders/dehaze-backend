package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "interventions")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(name = "scroll_trigger", length = 50)
    private String scrollTrigger;

    @Column(name = "trigger_type", length = 20)
    @Builder.Default
    private String triggerType = "manual";

    @Column(name = "trigger_app")
    private String triggerApp;

    @Column(name = "scroll_duration_minutes")
    private Integer scrollDurationMinutes;

    @Column(length = 20)
    @Builder.Default
    private String status = "pending";

    @Column(name = "was_productive")
    private Boolean wasProductive;

    @Column(length = 20)
    private String mood;

    @Column(name = "xp_earned")
    @Builder.Default
    private Integer xpEarned = 0;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
