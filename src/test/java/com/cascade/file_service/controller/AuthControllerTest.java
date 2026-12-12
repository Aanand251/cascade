
package com.cascade.file_service.controller;

import com.cascade.file_service.dto.LoginRequest;
import com.cascade.file_service.dto.LoginResponse;
import com.cascade.file_service.service.AuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .build();
    }

    // ---------------- REGISTER ----------------

    @Test
    void shouldRegisterSuccessfully() throws Exception {

        String requestJson = """
                {
                    "email": "test@example.com",
                    "password": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated());

        verify(authService).register(any());
    }

    // ---------------- EMAIL VERIFICATION ----------------

    @Test
    void shouldVerifyEmailSuccessfully() throws Exception {

        mockMvc.perform(get("/api/auth/verify-email")
                        .param("token", "valid-token"))
                .andExpect(status().isNoContent());

        verify(authService).verifyEmail("valid-token");
    }

    @Test
    void shouldReturnBadRequestWhenVerificationTokenIsMissing()
            throws Exception {

        mockMvc.perform(get("/api/auth/verify-email"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).verifyEmail(any());
    }

    // ---------------- LOGIN ----------------

    @Test
    void shouldLoginSuccessfully() throws Exception {

        String requestJson = """
                {
                    "email": "test@example.com",
                    "password": "Password123!"
                }
                """;

        LoginResponse response =
                new LoginResponse(
                        "test-jwt-token",
                        "Bearer",
                        900L
                );

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("test-jwt-token"))
                .andExpect(jsonPath("$.tokenType")
                        .value("Bearer"))
                .andExpect(jsonPath("$.expiresIn")
                        .value(900));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void shouldReturnBadRequestForMalformedLoginJson()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json}"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }
}
