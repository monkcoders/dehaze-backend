package com.dehaze.service;

import com.dehaze.config.DehazeConfig;
import com.dehaze.dto.request.LoginRequest;
import com.dehaze.dto.request.OnboardingRequest;
import com.dehaze.dto.request.RefreshTokenRequest;
import com.dehaze.dto.request.RegisterRequest;
import com.dehaze.dto.response.AuthResponse;
import com.dehaze.dto.response.UserResponse;
import com.dehaze.exception.DuplicateResourceException;
import com.dehaze.exception.UnauthorizedException;
import com.dehaze.model.User;
import com.dehaze.repository.UserRepository;
import com.dehaze.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private DehazeConfig dehazeConfig;

    @InjectMocks private AuthService authService;

    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testUser = User.builder()
                .id(testUserId)
                .username("testuser")
                .email("test@example.com")
                .passwordHash("$2a$12$hashedpassword")
                .xp(0)
                .level(1)
                .currentStreak(0)
                .longestStreak(0)
                .onboardingComplete(false)
                .subscriptionStatus("trial")
                .build();
    }

    @Test
    @DisplayName("Register creates user and returns tokens")
    void register_success() {
        DehazeConfig.Trial trial = new DehazeConfig.Trial();
        trial.setDurationDays(10);
        when(dehazeConfig.getTrial()).thenReturn(trial);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$12$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(testUserId);
            return u;
        });
        when(jwtTokenProvider.generateAccessToken(any(), anyString())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        RegisterRequest request = RegisterRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .build();

        AuthResponse response = authService.register(request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(response.getUser().getUsername()).isEqualTo("testuser");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");

        verify(userRepository).save(any(User.class));
        verify(userRepository).updateRefreshTokenHash(eq(testUserId), anyString());
    }

    @Test
    @DisplayName("Register fails on duplicate email")
    void register_duplicateEmail() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        RegisterRequest request = RegisterRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .build();

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Email already registered");
    }

    @Test
    @DisplayName("Login returns tokens for valid credentials")
    void login_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password123", testUser.getPasswordHash())).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any(), anyString())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("Login fails for wrong password")
    void login_wrongPassword() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", testUser.getPasswordHash())).thenReturn(false);

        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("wrong")
                .build();

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("Login fails for nonexistent user")
    void login_userNotFound() {
        when(userRepository.findByEmail("nonexist@example.com")).thenReturn(Optional.empty());

        LoginRequest request = LoginRequest.builder()
                .email("nonexist@example.com")
                .password("password123")
                .build();

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("getCurrentUser returns user response")
    void getCurrentUser_success() {
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(testUser));

        UserResponse response = authService.getCurrentUser(testUserId);

        assertThat(response.getId()).isEqualTo(testUserId);
        assertThat(response.getUsername()).isEqualTo("testuser");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("Onboarding completes successfully and returns tokens")
    void onboarding_success() {
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtTokenProvider.generateAccessToken(any(), anyString())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        OnboardingRequest request = OnboardingRequest.builder()
                .scrollTriggers(java.util.List.of("boredom", "stress"))
                .build();

        AuthResponse response = authService.completeOnboarding(testUserId, request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getUser().getOnboardingComplete()).isTrue();
        assertThat(response.getUser().getScrollTriggers()).containsExactly("boredom", "stress");

        verify(userRepository).save(any(User.class));
        verify(userRepository).updateRefreshTokenHash(eq(testUserId), anyString());
    }
}
