package com.dehaze.controller;

import com.dehaze.dto.request.CheckinReturnRequest;
import com.dehaze.dto.response.CheckinResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.CheckinService;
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
@RequestMapping("/api/checkins")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;

    @PostMapping("/away")
    public ResponseEntity<CheckinResponse> away(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(checkinService.recordAway(principal.getUserId()));
    }

    @PostMapping("/return")
    public ResponseEntity<CheckinResponse> returnCheckin(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody CheckinReturnRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(checkinService.recordReturn(principal.getUserId(), request));
    }

    @GetMapping
    public ResponseEntity<Page<CheckinResponse>> list(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam(required = false) String type,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(checkinService.getCheckins(principal.getUserId(), type, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CheckinResponse> get(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(checkinService.getCheckin(principal.getUserId(), id));
    }
}
