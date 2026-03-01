package com.dehaze.controller;

import com.dehaze.dto.request.LoginRequest;
import com.dehaze.dto.request.RegisterRequest;
import com.dehaze.dto.response.AuthResponse;
import com.dehaze.dto.response.UserResponse;
import com.dehaze.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock private AuthService authService;
    @InjectMocks private AuthController authController;

    private final UUID testUserId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setCustomArgumentResolvers(new TestAuthPrincipalResolver(testUserId))
                .build();
    }

    @Test
    @DisplayName("POST /api/auth/register returns 201 with tokens")
    void register_success() throws Exception {
        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .user(UserResponse.builder()
                        .id(testUserId).username("newuser").email("new@example.com")
                        .level(1).xp(0).onboardingComplete(false)
                        .subscriptionStatus("trial")
                        .createdAt(LocalDateTime.now())
                        .build())
                .build();
        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        RegisterRequest request = RegisterRequest.builder()
                .username("newuser")
                .email("new@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.user.username").value("newuser"));
    }

    @Test
    @DisplayName("POST /api/auth/login returns 200 with tokens")
    void login_success() throws Exception {
        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .user(UserResponse.builder()
                        .id(testUserId).username("testuser").email("test@example.com")
                        .level(3).xp(250).onboardingComplete(true)
                        .subscriptionStatus("trial")
                        .createdAt(LocalDateTime.now())
                        .build())
                .build();
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.user.level").value(3));
    }

    @Test
    @DisplayName("GET /api/auth/me returns current user")
    void me_authenticated() throws Exception {
        UserResponse userResponse = UserResponse.builder()
                .id(testUserId).username("testuser").email("test@example.com")
                .level(3).xp(250).onboardingComplete(true)
                .subscriptionStatus("trial")
                .createdAt(LocalDateTime.now())
                .build();
        when(authService.getCurrentUser(testUserId)).thenReturn(userResponse);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.xp").value(250));
    }
}
