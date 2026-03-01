package com.dehaze.controller;

import com.dehaze.dto.request.CreateActivityRequest;
import com.dehaze.dto.request.UpdateActivityRequest;
import com.dehaze.dto.response.ActivityResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.ActivityService;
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
@RequestMapping("/api/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping
    public ResponseEntity<Page<ActivityResponse>> list(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(activityService.getUserActivities(principal.getUserId(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActivityResponse> get(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(activityService.getActivity(principal.getUserId(), id));
    }

    @PostMapping
    public ResponseEntity<ActivityResponse> create(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody CreateActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(activityService.createActivity(principal.getUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ActivityResponse> update(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateActivityRequest request) {
        return ResponseEntity.ok(activityService.updateActivity(principal.getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        activityService.deleteActivity(principal.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
