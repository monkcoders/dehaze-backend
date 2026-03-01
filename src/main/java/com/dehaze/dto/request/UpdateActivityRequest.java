package com.dehaze.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateActivityRequest {

    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    private String category;
    private Integer durationMin;
    private Integer durationMax;
    private String icon;
    private List<String> preferredTimeSlots;
}
