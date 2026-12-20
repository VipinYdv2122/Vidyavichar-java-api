package com.vipin.vidyavichar.security;

import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.entity.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET =
            "unit-test-secret-key-with-plenty-of-length-for-hs256!";

    private JwtService jwtService;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 60_000L);
        sampleUser = new User("Asha Rao", "asha@example.com", "hashed", Role.STUDENT);
        ReflectionTestUtils.setField(sampleUser, "id", 42L);
    }

    @Test
    void generateToken_extractsExpectedClaims() {
        String token = jwtService.generateToken(sampleUser);

        assertEquals("asha@example.com", jwtService.extractEmail(token));
        assertEquals(42L, jwtService.extractUserId(token));
        assertEquals("STUDENT", jwtService.extractRole(token));
        assertTrue(jwtService.isTokenValid(token, new CustomUserDetails(sampleUser)));
    }

    @Test
    void expiredToken_isRejected() {
        JwtService alreadyExpiredService = new JwtService(SECRET, -1_000L);
        String expiredToken = alreadyExpiredService.generateToken(sampleUser);

        assertFalse(jwtService.isTokenValid(expiredToken, new CustomUserDetails(sampleUser)));
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtService.generateToken(sampleUser);
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("ab") ? "cd" : "ab");

        assertFalse(jwtService.isTokenValid(tampered, new CustomUserDetails(sampleUser)));
        assertThrows(JwtException.class, () -> jwtService.extractEmail(tampered));
    }

    @Test
    void shortSecret_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("too-short", 60_000L));
    }
}
