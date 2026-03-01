package com.dehaze.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingRequest {

    @NotEmpty(message = "At least one scroll trigger is required")
    private List<String> scrollTriggers;

    private LocalTime sleepStart;
    private LocalTime sleepEnd;
    private LocalTime officeStart;
    private LocalTime officeEnd;
    private List<Integer> officeDays;
    private List<String> monitoredApps;
    private String country;
    private String city;
}
