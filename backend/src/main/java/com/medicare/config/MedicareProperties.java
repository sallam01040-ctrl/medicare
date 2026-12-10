package com.medicare.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "medicare")
public record MedicareProperties(
        Jwt jwt,
        Appointments appointments,
        Clinic clinic,
        Storage storage,
        BootstrapAdmin bootstrapAdmin,
        Reminders reminders,
        Seed seed,
        Cors cors,
        Mail mail,
        PasswordReset passwordReset
) {
    public record Jwt(String secret, Duration accessTtl, Duration refreshTtl, String issuer) {}

    public record Appointments(Duration cancellationCutoff, Duration minLeadTime, Duration bookingHorizon) {}

    public record Clinic(String defaultZone) {}

    public record Storage(String path) {}

    public record BootstrapAdmin(String email, String password) {}

    public record Reminders(boolean enabled) {}

    public record Seed(boolean enabled, String demoPassword) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Mail(String from, boolean enabled) {}

    public record PasswordReset(Duration ttl, int maxRequestsPerWindow, Duration rateWindow, String frontendResetUrl) {}
}
