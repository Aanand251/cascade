
package com.cascade.file_service.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    void shouldCreatePasswordEncoder() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();

        assertNotNull(encoder);
    }

    @Test
    void shouldEncodeAndMatchPassword() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();
        String password = "StrongPassword123!";

        String encoded = encoder.encode(password);

        assertNotEquals(password, encoded);
        assertTrue(encoder.matches(password, encoded));
    }

    @Test
    void shouldConvertAdminRoleFromJwt() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(createJwt("ADMIN"));

        assertNotNull(authentication);
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
    }

    @Test
    void shouldConvertUserRoleFromJwt() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(createJwt("USER"));

        assertNotNull(authentication);
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_USER".equals(a.getAuthority())));
    }


    @Test
    void shouldReturnNoAuthoritiesWhenRoleIsMissing() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(createJwt(null));

        assertNotNull(authentication);
        assertFalse(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().startsWith("ROLE_")));
    }

    @Test
    void shouldReturnNoAuthoritiesWhenRoleIsBlank() {
        JwtAuthenticationConverter converter =
                securityConfig.jwtAuthenticationConverter();

        var authentication = converter.convert(createJwt(" "));

        assertNotNull(authentication);
        assertFalse(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().startsWith("ROLE_")));
    }

    private Jwt createJwt(String role) {
        Jwt.Builder builder = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("sub", "test@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600));

        if (role != null) {
            builder.claim("role", role);
        }

        return builder.build();
    }
}
