package com.dehaze.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "levels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Level {

    @Id
    private Integer level;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "min_xp", nullable = false)
    private Integer minXp;
}
