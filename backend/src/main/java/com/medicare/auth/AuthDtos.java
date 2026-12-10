package com.medicare.auth;

import com.medicare.patient.BloodType;
import com.medicare.patient.Gender;
import com.medicare.user.UserDto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            UserDto user
    ) {}

    public record RegisterPatientRequest(
            @NotBlank(message = "{validation.required}")
            @Email(message = "{validation.email}")
            @Size(max = 255, message = "{validation.size}")
            String email,

            @NotBlank(message = "{validation.required}")
            String password,

            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String fullName,

            @Size(max = 40, message = "{validation.size}")
            String phone,

            @Pattern(regexp = "^(en|ar)$", message = "{validation.size}")
            String preferredLanguage,

            @Past(message = "{validation.size}")
            LocalDate dateOfBirth,

            Gender gender,
            BloodType bloodType
    ) {}

    public record RegisterDoctorRequest(
            @NotBlank(message = "{validation.required}")
            @Email(message = "{validation.email}")
            @Size(max = 255, message = "{validation.size}")
            String email,

            @NotBlank(message = "{validation.required}")
            String password,

            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String fullName,

            @Size(max = 40, message = "{validation.size}")
            String phone,

            @Pattern(regexp = "^(en|ar)$", message = "{validation.size}")
            String preferredLanguage,

            @NotNull(message = "{validation.required}")
            UUID specialtyId,

            @NotBlank(message = "{validation.required}")
            @Size(min = 3, max = 100, message = "{validation.size}")
            String licenseNumber,

            @Size(max = 2000, message = "{validation.size}")
            String bio,

            @Min(value = 0, message = "{validation.positive}")
            @Max(value = 80, message = "{validation.size}")
            int yearsOfExperience,

            @NotNull(message = "{validation.required}")
            @DecimalMin(value = "0.00", message = "{validation.positive}")
            BigDecimal consultationFee,

            @Size(max = 200, message = "{validation.size}")
            String clinicName,

            @Size(max = 500, message = "{validation.size}")
            String clinicAddress,

            @Size(max = 64, message = "{validation.size}")
            String timeZone
    ) {}

    public record LoginRequest(
            @NotBlank(message = "{validation.required}")
            @Email(message = "{validation.email}")
            String email,

            @NotBlank(message = "{validation.required}")
            String password
    ) {}

    public record RefreshRequest(
            @NotBlank(message = "{validation.required}")
            String refreshToken
    ) {}

    public record LogoutRequest(
            @NotBlank(message = "{validation.required}")
            String refreshToken
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "{validation.required}")
            @Email(message = "{validation.email}")
            String email
    ) {}

    public record ForgotPasswordResponse(String message) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "{validation.required}")
            String code,

            @NotBlank(message = "{validation.required}")
            String newPassword
    ) {}
}
