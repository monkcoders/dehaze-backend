package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityResponse {
    private UUID id;
    private String name;
    private String category;
    private Integer durationMin;
    private Integer durationMax;
    private String icon;
    private Integer timesCompleted;
    private Integer timesSuggested;
    private Integer timesSkipped;
    private Double dynamicRating;
    private List<String> preferredTimeSlots;
    private Boolean isActive;
    private LocalDateTime createdAt;
}
