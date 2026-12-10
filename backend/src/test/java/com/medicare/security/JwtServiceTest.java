package com.medicare.security;

import com.medicare.config.MedicareProperties;
import com.medicare.user.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static MedicareProperties props(Duration accessTtl) {
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        return new MedicareProperties(
                new MedicareProperties.Jwt(secret, accessTtl, Duration.ofDays(30), "medicare-api"),
                new MedicareProperties.Appointments(Duration.ofHours(2), Duration.ofHours(1), Duration.ofDays(90)),
                new MedicareProperties.Clinic("Africa/Cairo"),
                new MedicareProperties.Storage("./storage"),
                new MedicareProperties.BootstrapAdmin("", ""),
                new MedicareProperties.Reminders(false),
                new MedicareProperties.Seed(false, ""),
                new MedicareProperties.Cors(List.of("*")),
                new MedicareProperties.Mail("no-reply@medicare.local", false),
                new MedicareProperties.PasswordReset(Duration.ofMinutes(30), 3, Duration.ofMinutes(15), "http://localhost:5173/reset-password")
        );
    }

    @Test
    void generatesAndParsesValidAccessToken() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        JwtService service = new JwtService(props(Duration.ofMinutes(15)), clock);
        UUID userId = UUID.randomUUID();

        String token = service.generateAccessToken(userId, Role.DOCTOR);
        assertEquals(userId, service.parseUserId(token));
        assertEquals(900L, service.getAccessTtlSeconds());
    }

    @Test
    void rejectsExpiredAndTamperedTokens() {
        Instant issuedAt = Instant.parse("2026-12-10T10:00:00Z");
        JwtService issuer = new JwtService(props(Duration.ofMinutes(5)), Clock.fixed(issuedAt, ZoneOffset.UTC));
        String token = issuer.generateAccessToken(UUID.randomUUID(), Role.PATIENT);

        JwtService laterValidator = new JwtService(props(Duration.ofMinutes(5)),
                Clock.fixed(issuedAt.plus(Duration.ofMinutes(6)), ZoneOffset.UTC));
        assertThrows(JwtException.class, () -> laterValidator.parseUserId(token));
        assertThrows(JwtException.class, () -> issuer.parseUserId(token + "tamper"));
    }

    @Test
    void rejectsShortJwtSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());
        MedicareProperties bad = new MedicareProperties(
                new MedicareProperties.Jwt(shortSecret, Duration.ofMinutes(15), Duration.ofDays(30), "medicare-api"),
                null, null, null, null, null, null, null, null, null
        );
        assertThrows(IllegalStateException.class, () -> new JwtService(bad, Clock.systemUTC()));
    }
}
