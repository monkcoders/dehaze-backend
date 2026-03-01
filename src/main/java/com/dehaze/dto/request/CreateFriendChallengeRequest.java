package com.dehaze.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFriendChallengeRequest {

    @NotNull(message = "Friend ID is required")
    private UUID friendId;

    @NotNull(message = "Challenge type is required")
    private String challengeType;

    @NotNull(message = "Target value is required")
    private Integer targetValue;
}
