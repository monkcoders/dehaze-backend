package com.dehaze.controller;

import com.dehaze.dto.request.LoginRequest;
import com.dehaze.dto.request.OnboardingRequest;
import com.dehaze.dto.request.RefreshTokenRequest;
import com.dehaze.dto.request.RegisterRequest;
import com.dehaze.dto.response.AuthResponse;
import com.dehaze.dto.response.UserResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getUserId()));
    }

    @PutMapping("/onboarding")
    public ResponseEntity<AuthResponse> onboarding(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody OnboardingRequest request) {
        return ResponseEntity.ok(authService.completeOnboarding(principal.getUserId(), request));
    }
}
