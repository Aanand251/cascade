
package com.cascade.file_service.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@ExtendWith(MockitoExtension.class)
class DevEmailServiceTest {

    @InjectMocks
    private DevEmailService devEmailService;

    @Test
    void shouldLogVerificationEmailWithoutThrowingException() {
        String email = "test@example.com";
        String verificationUrl =
                "http://localhost:3000/verify-email?token=test-token";

        assertDoesNotThrow(() ->
                devEmailService.sendVerificationEmail(
                        email,
                        verificationUrl
                )
        );
    }

    @Test
    void shouldHandleNullEmailAndVerificationUrlWithoutThrowing() {
        assertDoesNotThrow(() ->
                devEmailService.sendVerificationEmail(null, null)
        );
    }

    @Test
    void shouldHandleBlankEmailAndVerificationUrlWithoutThrowing() {
        assertDoesNotThrow(() ->
                devEmailService.sendVerificationEmail("", "")
        );
    }
}
