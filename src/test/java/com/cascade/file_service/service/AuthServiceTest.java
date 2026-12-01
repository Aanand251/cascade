
package com.cascade.file_service.service;

import com.cascade.file_service.dto.LoginRequest;
import com.cascade.file_service.dto.LoginResponse;
import com.cascade.file_service.dto.RegisterRequest;
import com.cascade.file_service.entity.EmailVerificationToken;
import com.cascade.file_service.entity.Role;
import com.cascade.file_service.entity.User;
import com.cascade.file_service.repository.EmailVerificationTokenRepository;
import com.cascade.file_service.repository.UserRepository;
import com.cascade.file_service.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        org.springframework.test.util.ReflectionTestUtils
                .setField(authService, "frontendUrl", "http://localhost:3000");

        org.springframework.test.util.ReflectionTestUtils
                .setField(authService, "expirationMinutes", 30L);
    }

    // ---------------- REGISTER ----------------

    @Test
    void shouldRegisterUserAndSendVerificationEmail() {
        RegisterRequest request =
                new RegisterRequest("  TEST@EXAMPLE.COM  ", "Password123!");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123!"))
                .thenReturn("hashed-password");

        authService.register(request);

        verify(userRepository).save(argThat(user ->
                user.getEmail().equals("test@example.com")
                        && user.getPasswordHash().equals("hashed-password")
                        && user.getRole() == Role.USER
                        && user.isEnabled()
                        && !user.isEmailVerified()
        ));

        verify(tokenRepository).save(argThat(token ->
                token.getTokenHash() != null
                        && token.getTokenHash().length() == 64
                        && token.getExpiresAt() != null
        ));

        verify(emailService).sendVerificationEmail(
                eq("test@example.com"),
                argThat(url ->
                        url.startsWith("http://localhost:3000/verify-email?token=")
                                && url.length() > "http://localhost:3000/verify-email?token=".length()
                )
        );
    }

    @Test
    void shouldRejectRegistrationWhenEmailAlreadyExists() {
        RegisterRequest request =
                new RegisterRequest("test@example.com", "Password123!");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> authService.register(request));

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendVerificationEmail(anyString(), anyString());
    }

    // ---------------- EMAIL VERIFICATION ----------------

    @Test
    void shouldVerifyEmailSuccessfully() {
        String rawToken = "valid-raw-token";

        User user = User.builder()
                .email("test@example.com")
                .enabled(true)
                .emailVerified(false)
                .build();

        EmailVerificationToken token = EmailVerificationToken.builder()
                .user(user)
                .tokenHash(null)
                .expiresAt(OffsetDateTime.now().plusMinutes(10))
                .build();

        // AuthService hashes the raw token before looking it up.
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        authService.verifyEmail(rawToken);

        assertTrue(user.isEmailVerified());
        assertNotNull(user.getEmailVerifiedAt());
        assertNotNull(token.getUsedAt());

        verify(userRepository).save(user);
        verify(tokenRepository).save(token);
    }

    @Test
    void shouldRejectNullVerificationToken() {
        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail(null));

        verify(tokenRepository, never()).findByTokenHash(anyString());
    }

    @Test
    void shouldRejectBlankVerificationToken() {
        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail("   "));

        verify(tokenRepository, never()).findByTokenHash(anyString());
    }

    @Test
    void shouldRejectUnknownVerificationToken() {
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail("unknown-token"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectAlreadyUsedVerificationToken() {
        EmailVerificationToken token = EmailVerificationToken.builder()
                .usedAt(OffsetDateTime.now())
                .expiresAt(OffsetDateTime.now().plusMinutes(10))
                .build();

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail("used-token"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectExpiredVerificationToken() {
        EmailVerificationToken token = EmailVerificationToken.builder()
                .expiresAt(OffsetDateTime.now().minusMinutes(1))
                .build();

        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail("expired-token"));

        verify(userRepository, never()).save(any());
    }

    // ---------------- LOGIN ----------------

    @Test
    void shouldLoginVerifiedEnabledUser() {
        String email = "test@example.com";

        User user = User.builder()
                .email(email)
                .enabled(true)
                .emailVerified(true)
                .build();

        LoginRequest request =
                new LoginRequest(" TEST@EXAMPLE.COM ", "Password123!");

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(jwtService.generateAccessToken(user))
                .thenReturn("jwt-access-token");

        when(jwtService.getAccessTokenExpirationSeconds())
                .thenReturn(900L);

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("jwt-access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());

        verify(authenticationManager).authenticate(any(
                UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateAccessToken(user);
    }

    @Test
    void shouldRejectLoginWhenUserDoesNotExist() {
        LoginRequest request =
                new LoginRequest("test@example.com", "Password123!");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> authService.login(request));

        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void shouldRejectLoginWhenAccountIsDisabled() {
        User user = User.builder()
                .email("test@example.com")
                .enabled(false)
                .emailVerified(true)
                .build();

        LoginRequest request =
                new LoginRequest("test@example.com", "Password123!");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> authService.login(request));

        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void shouldRejectLoginWhenEmailIsNotVerified() {
        User user = User.builder()
                .email("test@example.com")
                .enabled(true)
                .emailVerified(false)
                .build();

        LoginRequest request =
                new LoginRequest("test@example.com", "Password123!");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> authService.login(request));

        verify(jwtService, never()).generateAccessToken(any());
    }
}
