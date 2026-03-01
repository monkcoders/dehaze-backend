package com.dehaze.controller;

import com.dehaze.dto.request.CreateFriendChallengeRequest;
import com.dehaze.dto.response.ChallengeResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.ChallengeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/challenges")
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeService challengeService;

    @GetMapping("/daily")
    public ResponseEntity<List<ChallengeResponse>> daily(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(challengeService.getActiveDailyChallenges(principal.getUserId()));
    }

    @GetMapping("/weekly")
    public ResponseEntity<List<ChallengeResponse>> weekly(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(challengeService.getActiveWeeklyChallenges(principal.getUserId()));
    }

    @GetMapping("/friends")
    public ResponseEntity<List<ChallengeResponse>> friends(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(challengeService.getFriendChallenges(principal.getUserId()));
    }

    @GetMapping("/history")
    public ResponseEntity<Page<ChallengeResponse>> history(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(challengeService.getChallengeHistory(principal.getUserId(), pageable));
    }

    @PostMapping("/friend")
    public ResponseEntity<ChallengeResponse> createFriendChallenge(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody CreateFriendChallengeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(challengeService.createFriendChallenge(principal.getUserId(), request));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ChallengeResponse> accept(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(challengeService.acceptChallenge(principal.getUserId(), id));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ChallengeResponse> complete(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(challengeService.completeChallenge(principal.getUserId(), id));
    }
}
