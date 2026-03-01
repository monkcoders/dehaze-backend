package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "global_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlobalTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(name = "avg_completion_rate")
    @Builder.Default
    private Double avgCompletionRate = 0.0;

    @Column(name = "total_users")
    @Builder.Default
    private Integer totalUsers = 0;

    @Column(name = "task_embedding", columnDefinition = "vector(1536)")
    private float[] taskEmbedding;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
