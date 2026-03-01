package com.dehaze.controller;

import com.dehaze.dto.response.RecommendationResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping
    public ResponseEntity<List<RecommendationResponse>> recommend(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(recommendationService.getRecommendations(principal.getUserId(), limit));
    }

    @GetMapping("/llm")
    public ResponseEntity<RecommendationResponse> llmRecommend(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(recommendationService.getLLMRecommendation(principal.getUserId()));
    }
}
