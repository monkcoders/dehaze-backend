package com.dehaze.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private UUID id;
    private String username;
    private String email;
    private String displayName;
    private String avatarUrl;
    private LocalDateTime trialStart;
    private List<String> scrollTriggers;
    private LocalTime sleepStart;
    private LocalTime sleepEnd;
    private LocalTime officeStart;
    private LocalTime officeEnd;
    private List<Integer> officeDays;
    private List<String> monitoredApps;
    private Boolean onboardingComplete;
    private String subscriptionStatus;
    private Integer xp;
    private Integer level;
    private Integer currentStreak;
    private Integer longestStreak;
    private String country;
    private String city;
    private LocalDateTime createdAt;
}
