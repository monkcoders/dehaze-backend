package com.dehaze.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateActivityRequest {

    @NotBlank(message = "Activity name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    @NotBlank(message = "Category is required")
    private String category;

    @Min(value = 1, message = "Minimum duration must be at least 1 minute")
    @Max(value = 480, message = "Minimum duration must not exceed 480 minutes")
    private Integer durationMin;

    @Min(value = 1, message = "Maximum duration must be at least 1 minute")
    @Max(value = 480, message = "Maximum duration must not exceed 480 minutes")
    private Integer durationMax;

    @Size(max = 10, message = "Icon must not exceed 10 characters")
    private String icon;

    private List<String> preferredTimeSlots;
}
