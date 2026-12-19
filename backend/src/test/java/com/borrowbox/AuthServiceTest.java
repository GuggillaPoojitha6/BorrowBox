package com.borrowbox;

import com.borrowbox.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class AuthServiceTest {

    @Test
    void jwtUtil_generatesAndValidatesToken() {
        JwtUtil jwtUtil = new JwtUtil(
                "unit-test-secret-key-at-least-32-chars-long-001",
                3600_000L,
                86_400_000L,
                new ObjectMapper()
        );

        String token = jwtUtil.generateToken(42L, "user@borrowbox.test", List.of("ROLE_USER"), false);
        assertNotNull(token);
        assertEquals("user@borrowbox.test", jwtUtil.extractEmail(token));

        Map<String, Object> claims = jwtUtil.parseAndValidate(token);
        assertEquals(42, ((Number) claims.get("uid")).intValue());
    }

    @Test
    void jwtUtil_rejectsExpiredOrTamperedToken() {
        ObjectMapper mapper = new ObjectMapper();
        JwtUtil expiredUtil = new JwtUtil(
                "unit-test-secret-key-at-least-32-chars-long-001",
                -10_000L,
                -10_000L,
                mapper
        );

        String expired = expiredUtil.generateToken(1L, "a@b.c", List.of("ROLE_USER"), false);
        assertThrows(IllegalArgumentException.class, () -> expiredUtil.parseAndValidate(expired));

        JwtUtil validUtil = new JwtUtil(
                "unit-test-secret-key-at-least-32-chars-long-001",
                3600_000L,
                86_400_000L,
                mapper
        );
        String valid = validUtil.generateToken(1L, "a@b.c", List.of("ROLE_USER"), false);
        String tampered = valid.substring(0, valid.length() - 2) + "xx";
        assertThrows(IllegalArgumentException.class, () -> validUtil.parseAndValidate(tampered));

        assertEquals(64, validUtil.sha256Hex(valid).length());
    }
}
