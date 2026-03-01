package com.dehaze.controller;

import com.dehaze.dto.request.CreateActivityRequest;
import com.dehaze.dto.request.UpdateActivityRequest;
import com.dehaze.dto.response.ActivityResponse;
import com.dehaze.service.ActivityService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ActivityControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock private ActivityService activityService;
    @InjectMocks private ActivityController activityController;

    private UUID userId;
    private UUID activityId;
    private ActivityResponse sampleResponse;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        activityId = UUID.randomUUID();

        mockMvc = MockMvcBuilders.standaloneSetup(activityController)
                .setCustomArgumentResolvers(
                        new TestAuthPrincipalResolver(userId),
                        new PageableHandlerMethodArgumentResolver()
                )
                .build();

        sampleResponse = ActivityResponse.builder()
                .id(activityId).name("Walk").category("physical")
                .durationMin(10).durationMax(30).icon("🏃")
                .timesCompleted(5).timesSuggested(8).timesSkipped(1)
                .dynamicRating(0.7).isActive(true)
                .preferredTimeSlots(List.of("morning"))
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("GET /api/activities returns paginated list")
    void list_success() throws Exception {
        Page<ActivityResponse> page = new PageImpl<>(List.of(sampleResponse), PageRequest.of(0, 20), 1);
        when(activityService.getUserActivities(eq(userId), any())).thenReturn(page);

        mockMvc.perform(get("/api/activities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Walk"))
                .andExpect(jsonPath("$.content[0].category").value("physical"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /api/activities/{id} returns single activity")
    void get_success() throws Exception {
        when(activityService.getActivity(userId, activityId)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/activities/{id}", activityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(activityId.toString()))
                .andExpect(jsonPath("$.dynamicRating").value(0.7));
    }

    @Test
    @DisplayName("POST /api/activities creates activity and returns 201")
    void create_success() throws Exception {
        when(activityService.createActivity(eq(userId), any(CreateActivityRequest.class)))
                .thenReturn(sampleResponse);

        CreateActivityRequest request = CreateActivityRequest.builder()
                .name("Walk")
                .category("physical")
                .durationMin(10)
                .durationMax(30)
                .build();

        mockMvc.perform(post("/api/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Walk"));
    }

    @Test
    @DisplayName("PUT /api/activities/{id} updates activity")
    void update_success() throws Exception {
        ActivityResponse updated = ActivityResponse.builder()
                .id(activityId).name("Jog").category("physical")
                .durationMin(15).durationMax(45).dynamicRating(0.7).isActive(true)
                .createdAt(LocalDateTime.now()).build();
        when(activityService.updateActivity(eq(userId), eq(activityId), any(UpdateActivityRequest.class)))
                .thenReturn(updated);

        UpdateActivityRequest request = UpdateActivityRequest.builder()
                .name("Jog")
                .durationMin(15)
                .durationMax(45)
                .build();

        mockMvc.perform(put("/api/activities/{id}", activityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jog"));
    }

    @Test
    @DisplayName("DELETE /api/activities/{id} returns 204")
    void delete_success() throws Exception {
        doNothing().when(activityService).deleteActivity(userId, activityId);

        mockMvc.perform(delete("/api/activities/{id}", activityId))
                .andExpect(status().isNoContent());

        verify(activityService).deleteActivity(userId, activityId);
    }
}
