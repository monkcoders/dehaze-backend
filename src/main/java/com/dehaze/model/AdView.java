package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ad_views")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdView {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "ad_type", length = 20)
    private String adType;

    @Column(name = "ad_category", length = 50)
    private String adCategory;

    @Column(name = "viewed_at")
    @Builder.Default
    private LocalDateTime viewedAt = LocalDateTime.now();

    @Column(name = "unlock_expires_at")
    private LocalDateTime unlockExpiresAt;
}
