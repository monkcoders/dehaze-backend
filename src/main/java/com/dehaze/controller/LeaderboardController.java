package com.dehaze.controller;

import com.dehaze.dto.response.LeaderboardEntryResponse;
import com.dehaze.dto.response.MyRankResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.LeaderboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping("/global")
    public ResponseEntity<Page<LeaderboardEntryResponse>> global(
            @RequestParam(defaultValue = "weekly") String period,
            @PageableDefault(size = 50) Pageable pageable) {
        return ResponseEntity.ok(leaderboardService.getGlobalLeaderboard(period, pageable));
    }

    @GetMapping("/friends")
    public ResponseEntity<List<LeaderboardEntryResponse>> friends(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(leaderboardService.getFriendsLeaderboard(principal.getUserId()));
    }

    @GetMapping("/me")
    public ResponseEntity<MyRankResponse> myRank(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(leaderboardService.getMyRank(principal.getUserId()));
    }
}
