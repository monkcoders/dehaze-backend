package com.dehaze.controller;

import com.dehaze.dto.request.SyncUsageStatsRequest;
import com.dehaze.dto.response.UsageComparisonResponse;
import com.dehaze.dto.response.UsageStatsResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.UsageStatsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/usage")
@RequiredArgsConstructor
public class UsageStatsController {

    private final UsageStatsService usageStatsService;

    @PostMapping("/sync")
    public ResponseEntity<UsageStatsResponse> sync(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody SyncUsageStatsRequest request) {
        return ResponseEntity.ok(usageStatsService.syncStats(principal.getUserId(), request));
    }

    @GetMapping("/today")
    public ResponseEntity<UsageStatsResponse> today(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(usageStatsService.getTodayStats(principal.getUserId()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<UsageStatsResponse>> history(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(usageStatsService.getStats(principal.getUserId(), start, end));
    }

    @GetMapping("/comparison")
    public ResponseEntity<UsageComparisonResponse> comparison(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(usageStatsService.getComparison(principal.getUserId()));
    }
}
