
package com.cascade.file_service.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminController adminController = new AdminController();

        mockMvc = MockMvcBuilders
                .standaloneSetup(adminController)
                .build();
    }

    @Test
    void shouldReturnAdminWelcomeMessage() throws Exception {

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "admin@example.com",
                        null,
                        List.of()
                );

        mockMvc.perform(get("/api/admin/test")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Hello ADMIN: admin@example.com"
                ));
    }

    @Test
    void shouldReturnDifferentAuthenticatedUsername() throws Exception {

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "another-admin@example.com",
                        null,
                        List.of()
                );

        mockMvc.perform(get("/api/admin/test")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Hello ADMIN: another-admin@example.com"
                ));
    }
}
