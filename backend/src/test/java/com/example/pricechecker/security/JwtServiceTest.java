package com.example.pricechecker.security;

import com.example.pricechecker.account.AccountRole;
import com.example.pricechecker.account.UserAccount;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private static final String SECRET = "a-local-test-secret-with-at-least-32-bytes";

    @Test
    void issuesAndParsesAccountRoleToken() {
        JwtService jwtService = new JwtService(SECRET, Duration.ofHours(1));
        UserAccount account = new UserAccount(
                "shopper@example.com", null, "unused", AccountRole.SHOPPER);

        JwtService.AuthenticatedAccount parsed = jwtService.parse(jwtService.issue(account));

        assertEquals("shopper@example.com", parsed.email());
        assertEquals(AccountRole.SHOPPER, parsed.role());
    }

    @Test
    void rejectsSecretShorterThanThirtyTwoBytes() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("too-short", Duration.ofHours(1)));
    }

    @Test
    void rejectsTokensSignedWithDifferentSecret() {
        JwtService issuer = new JwtService(SECRET, Duration.ofHours(1));
        JwtService verifier = new JwtService(
                "another-local-test-secret-with-at-least-32-bytes", Duration.ofHours(1));
        String token = issuer.issue(new UserAccount(
                "user@example.com", null, "unused", AccountRole.RETAILER));

        assertThrows(JwtException.class, () -> verifier.parse(token));
    }
}
