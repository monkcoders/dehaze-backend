package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "activities")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(name = "duration_min")
    @Builder.Default
    private Integer durationMin = 5;

    @Column(name = "duration_max")
    @Builder.Default
    private Integer durationMax = 30;

    @Column(length = 10)
    private String icon;

    @Column(name = "times_completed")
    @Builder.Default
    private Integer timesCompleted = 0;

    @Column(name = "times_suggested")
    @Builder.Default
    private Integer timesSuggested = 0;

    @Column(name = "times_skipped")
    @Builder.Default
    private Integer timesSkipped = 0;

    @Column(name = "consecutive_skips")
    @Builder.Default
    private Integer consecutiveSkips = 0;

    @Column(name = "dynamic_rating")
    @Builder.Default
    private Double dynamicRating = 0.5;

    @Column(name = "preferred_time_slots", columnDefinition = "TEXT[]")
    private String[] preferredTimeSlots;

    @Column(name = "task_embedding", columnDefinition = "vector(1536)")
    private float[] taskEmbedding;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
