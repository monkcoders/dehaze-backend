package com.dehaze.controller;

import com.dehaze.dto.response.BadgeResponse;
import com.dehaze.dto.response.UserResponse;
import com.dehaze.dto.response.XpProfileResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.AuthService;
import com.dehaze.service.GamificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final GamificationService gamificationService;
    private final AuthService authService;

    @GetMapping("/xp")
    public ResponseEntity<XpProfileResponse> xpProfile(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(gamificationService.getXpProfile(principal.getUserId()));
    }

    @GetMapping("/badges")
    public ResponseEntity<List<BadgeResponse>> badges(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(gamificationService.getAllBadgesForUser(principal.getUserId()));
    }

    @GetMapping
    public ResponseEntity<UserResponse> profile(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getUserId()));
    }
}
