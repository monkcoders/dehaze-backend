package com.dehaze.controller;

import com.dehaze.dto.request.AddFriendRequest;
import com.dehaze.dto.response.FriendResponse;
import com.dehaze.security.DehazeUserPrincipal;
import com.dehaze.service.FriendService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/friends")
@RequiredArgsConstructor
public class FriendController {

    private final FriendService friendService;

    @PostMapping
    public ResponseEntity<FriendResponse> add(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @Valid @RequestBody AddFriendRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(friendService.addFriend(principal.getUserId(), request));
    }

    @GetMapping
    public ResponseEntity<List<FriendResponse>> list(
            @AuthenticationPrincipal DehazeUserPrincipal principal) {
        return ResponseEntity.ok(friendService.getFriends(principal.getUserId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(
            @AuthenticationPrincipal DehazeUserPrincipal principal,
            @PathVariable UUID id) {
        friendService.removeFriend(principal.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
