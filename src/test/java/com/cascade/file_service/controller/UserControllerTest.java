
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

class UserControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        UserController userController = new UserController();

        mockMvc = MockMvcBuilders
                .standaloneSetup(userController)
                .build();
    }

    @Test
    void shouldReturnUserWelcomeMessage() throws Exception {

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "user@example.com",
                        null,
                        List.of()
                );

        mockMvc.perform(get("/api/user/test")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Hello USER: user@example.com"
                ));
    }

    @Test
    void shouldReturnDifferentAuthenticatedUsername() throws Exception {

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "another-user@example.com",
                        null,
                        List.of()
                );

        mockMvc.perform(get("/api/user/test")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Hello USER: another-user@example.com"
                ));
    }
}
