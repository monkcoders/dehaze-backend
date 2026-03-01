package com.dehaze.service;

import com.dehaze.dto.request.CheckinReturnRequest;
import com.dehaze.dto.response.CheckinResponse;
import com.dehaze.dto.response.XpAwardResult;
import com.dehaze.exception.BadRequestException;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.model.Checkin;
import com.dehaze.repository.CheckinRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckinServiceTest {

    @Mock private CheckinRepository checkinRepository;
    @Mock private GamificationService gamificationService;

    @InjectMocks private CheckinService checkinService;

    private UUID userId;
    private UUID checkinId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        checkinId = UUID.randomUUID();
    }

    @Test
    @DisplayName("recordAway creates away checkin")
    void recordAway_success() {
        when(checkinRepository.findPendingAwaySession(userId)).thenReturn(Optional.empty());
        when(checkinRepository.save(any(Checkin.class))).thenAnswer(inv -> {
            Checkin c = inv.getArgument(0);
            c.setId(checkinId);
            return c;
        });

        CheckinResponse response = checkinService.recordAway(userId);

        assertThat(response.getType()).isEqualTo("away");
        verify(checkinRepository).save(any(Checkin.class));
    }

    @Test
    @DisplayName("recordAway fails when session already active")
    void recordAway_alreadyActive() {
        Checkin existing = Checkin.builder().id(checkinId).userId(userId).type("away").build();
        when(checkinRepository.findPendingAwaySession(userId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> checkinService.recordAway(userId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already have an active away session");
    }

    @Test
    @DisplayName("recordReturn creates return checkin with base XP")
    void recordReturn_baseXp() {
        when(checkinRepository.save(any(Checkin.class))).thenAnswer(inv -> {
            Checkin c = inv.getArgument(0);
            c.setId(checkinId);
            return c;
        });
        when(gamificationService.awardXp(any(), anyInt())).thenReturn(
                XpAwardResult.builder().xpAwarded(10).totalXp(110).leveledUp(false).build());

        UUID awaySessionId = UUID.randomUUID();
        CheckinReturnRequest request = CheckinReturnRequest.builder()
                .awaySessionId(awaySessionId)
                .durationMinutes(20)
                .activityDone("Went for a walk")
                .wasProductive(false)
                .mood("neutral")
                .build();

        CheckinResponse response = checkinService.recordReturn(userId, request);

        assertThat(response.getType()).isEqualTo("return");
        assertThat(response.getXpEarned()).isEqualTo(10);
        verify(gamificationService).awardXp(userId, 10);
        verify(gamificationService).updateStreak(userId);
        verify(gamificationService).checkAndAwardBadges(userId);
    }

    @Test
    @DisplayName("recordReturn awards productive bonus")
    void recordReturn_productiveBonus() {
        when(checkinRepository.save(any(Checkin.class))).thenAnswer(inv -> {
            Checkin c = inv.getArgument(0);
            c.setId(checkinId);
            return c;
        });
        when(gamificationService.awardXp(any(), anyInt())).thenReturn(
                XpAwardResult.builder().xpAwarded(15).totalXp(115).leveledUp(false).build());

        CheckinReturnRequest request = CheckinReturnRequest.builder()
                .durationMinutes(30)
                .activityDone("Read a chapter")
                .wasProductive(true)
                .mood("good")
                .build();

        CheckinResponse response = checkinService.recordReturn(userId, request);

        assertThat(response.getXpEarned()).isEqualTo(15); // 10 base + 5 bonus
        verify(gamificationService).awardXp(userId, 15);
    }

    @Test
    @DisplayName("recordReturn includes community tip")
    void recordReturn_withCommunityTip() {
        when(checkinRepository.save(any(Checkin.class))).thenAnswer(inv -> {
            Checkin c = inv.getArgument(0);
            c.setId(checkinId);
            return c;
        });
        when(gamificationService.awardXp(any(), anyInt())).thenReturn(
                XpAwardResult.builder().xpAwarded(10).totalXp(110).leveledUp(false).build());

        CheckinReturnRequest request = CheckinReturnRequest.builder()
                .durationMinutes(10)
                .activityDone("Stretching")
                .communityTip("Even 10 minutes away helps!")
                .build();

        CheckinResponse response = checkinService.recordReturn(userId, request);

        assertThat(response.getCommunityTip()).isEqualTo("Even 10 minutes away helps!");
    }

    @Test
    @DisplayName("getCheckins with type filter returns filtered page")
    void getCheckins_withTypeFilter() {
        Pageable pageable = PageRequest.of(0, 20);
        Checkin awayCheckin = Checkin.builder().id(checkinId).userId(userId).type("away")
                .createdAt(LocalDateTime.now()).build();
        Page<Checkin> page = new PageImpl<>(List.of(awayCheckin), pageable, 1);
        when(checkinRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, "away", pageable))
                .thenReturn(page);

        Page<CheckinResponse> result = checkinService.getCheckins(userId, "away", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getType()).isEqualTo("away");
    }

    @Test
    @DisplayName("getCheckins without filter returns all")
    void getCheckins_noFilter() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Checkin> page = new PageImpl<>(List.of(), pageable, 0);
        when(checkinRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)).thenReturn(page);

        Page<CheckinResponse> result = checkinService.getCheckins(userId, null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(0);
    }

    @Test
    @DisplayName("getCheckin returns single checkin for owner")
    void getCheckin_success() {
        Checkin checkin = Checkin.builder().id(checkinId).userId(userId).type("away")
                .createdAt(LocalDateTime.now()).build();
        when(checkinRepository.findByIdAndUserId(checkinId, userId)).thenReturn(Optional.of(checkin));

        CheckinResponse response = checkinService.getCheckin(userId, checkinId);

        assertThat(response.getId()).isEqualTo(checkinId);
    }

    @Test
    @DisplayName("getCheckin throws for non-existent")
    void getCheckin_notFound() {
        when(checkinRepository.findByIdAndUserId(checkinId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkinService.getCheckin(userId, checkinId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
