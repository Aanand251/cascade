
package com.cascade.file_service.service;

import com.cascade.file_service.entity.Role;
import com.cascade.file_service.entity.User;
import com.cascade.file_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminBootstrapService adminBootstrapService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                adminBootstrapService, "enabled", true);

        ReflectionTestUtils.setField(
                adminBootstrapService, "adminEmail", "admin@example.com");
    }

    @Test
    void shouldDoNothingWhenBootstrapIsDisabled() {
        ReflectionTestUtils.setField(
                adminBootstrapService, "enabled", false);

        adminBootstrapService.run();

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectBlankAdminEmail() {
        ReflectionTestUtils.setField(
                adminBootstrapService, "adminEmail", "   ");

        assertThrows(
                IllegalStateException.class,
                () -> adminBootstrapService.run()
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectWhenAdminUserDoesNotExist() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> adminBootstrapService.run()
        );

        verify(userRepository).findByEmail("admin@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldPromoteExistingUserToAdmin() {
        User user = User.builder()
                .email("admin@example.com")
                .role(Role.USER)
                .enabled(true)
                .emailVerified(true)
                .build();

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(user));

        adminBootstrapService.run();

        assertEquals(Role.ADMIN, user.getRole());

        verify(userRepository).findByEmail("admin@example.com");
        verify(userRepository).save(user);
    }

    @Test
    void shouldTrimAndLowercaseAdminEmail() {
        ReflectionTestUtils.setField(
                adminBootstrapService,
                "adminEmail",
                "  ADMIN@EXAMPLE.COM  "
        );

        User user = User.builder()
                .email("admin@example.com")
                .role(Role.USER)
                .build();

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(user));

        adminBootstrapService.run();

        assertEquals(Role.ADMIN, user.getRole());

        verify(userRepository).findByEmail("admin@example.com");
        verify(userRepository).save(user);
    }
}
