package com.dehaze.controller;

import com.dehaze.dto.request.CompleteInterventionRequest;
import com.dehaze.dto.request.CreateInterventionRequest;
import com.dehaze.dto.response.InterventionResponse;
import com.dehaze.dto.response.InterventionStatsResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.InterventionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/interventions")
@RequiredArgsConstructor
public class InterventionController {

    private final InterventionService interventionService;

    @PostMapping
    public ResponseEntity<InterventionResponse> create(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody CreateInterventionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(interventionService.createIntervention(principal.getUserId(), request));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<InterventionResponse> complete(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody CompleteInterventionRequest request) {
        return ResponseEntity.ok(interventionService.completeIntervention(principal.getUserId(), id, request));
    }

    @PostMapping("/{id}/skip")
    public ResponseEntity<InterventionResponse> skip(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(interventionService.skipIntervention(principal.getUserId(), id));
    }

    @GetMapping
    public ResponseEntity<Page<InterventionResponse>> list(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(interventionService.getInterventions(principal.getUserId(), status, pageable));
    }

    @GetMapping("/stats")
    public ResponseEntity<InterventionStatsResponse> stats(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(interventionService.getStats(principal.getUserId()));
    }
}
