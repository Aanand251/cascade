package com.cascade.file_service.service;

import com.cascade.file_service.entity.User;
import com.cascade.file_service.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;


    // -----------------------------------------
    // findByEmail()
    // -----------------------------------------

    @Test
    void shouldReturnUserWhenEmailExists() {

        // Arrange
        String email = "test@example.com";

        User user = User.builder()
                .email(email)
                .build();

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));


        // Act
        Optional<User> result = userService.findByEmail(email);


        // Assert
        assertTrue(result.isPresent());
        assertEquals(email, result.get().getEmail());
        assertEquals(user, result.get());

        verify(userRepository).findByEmail(email);
    }


    @Test
    void shouldReturnEmptyWhenEmailDoesNotExist() {

        // Arrange
        String email = "unknown@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());


        // Act
        Optional<User> result = userService.findByEmail(email);


        // Assert
        assertTrue(result.isEmpty());

        verify(userRepository).findByEmail(email);
    }


    // -----------------------------------------
    // existsByEmail()
    // -----------------------------------------

    @Test
    void shouldReturnTrueWhenEmailExists() {

        // Arrange
        String email = "test@example.com";

        when(userRepository.existsByEmail(email))
                .thenReturn(true);


        // Act
        boolean result = userService.existsByEmail(email);


        // Assert
        assertTrue(result);

        verify(userRepository).existsByEmail(email);
    }


    @Test
    void shouldReturnFalseWhenEmailDoesNotExist() {

        // Arrange
        String email = "unknown@example.com";

        when(userRepository.existsByEmail(email))
                .thenReturn(false);


        // Act
        boolean result = userService.existsByEmail(email);


        // Assert
        assertFalse(result);

        verify(userRepository).existsByEmail(email);
    }
}