package com.medicare.patient;

import com.medicare.user.User;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PatientDtos {

    private PatientDtos() {}

    public record PatientProfileDto(
            UUID id,
            String email,
            String fullName,
            String phone,
            String preferredLanguage,
            boolean hasPhoto,
            LocalDate dateOfBirth,
            Gender gender,
            BloodType bloodType,
            BigDecimal heightCm,
            BigDecimal weightKg,
            String address,
            String emergencyContactName,
            String emergencyContactPhone,
            Instant createdAt
    ) {
        public static PatientProfileDto from(User u, Patient p) {
            return new PatientProfileDto(
                    u.getId(),
                    u.getEmail(),
                    u.getFullName(),
                    u.getPhone(),
                    u.getPreferredLanguage(),
                    u.getPhotoPath() != null,
                    p.getDateOfBirth(),
                    p.getGender(),
                    p.getBloodType(),
                    p.getHeightCm(),
                    p.getWeightKg(),
                    p.getAddress(),
                    p.getEmergencyContactName(),
                    p.getEmergencyContactPhone(),
                    p.getCreatedAt()
            );
        }
    }

    public record UpdatePatientProfileRequest(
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
            BloodType bloodType,

            @DecimalMin(value = "0.01", message = "{validation.positive}")
            @DecimalMax(value = "300.00", message = "{validation.size}")
            BigDecimal heightCm,

            @DecimalMin(value = "0.01", message = "{validation.positive}")
            @DecimalMax(value = "500.00", message = "{validation.size}")
            BigDecimal weightKg,

            @Size(max = 500, message = "{validation.size}")
            String address,

            @Size(max = 150, message = "{validation.size}")
            String emergencyContactName,

            @Size(max = 40, message = "{validation.size}")
            String emergencyContactPhone
    ) {}

    public record MedicalConditionDto(
            UUID id,
            String name,
            String description,
            LocalDate diagnosedOn,
            ConditionStatus status,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static MedicalConditionDto from(MedicalCondition c) {
            return new MedicalConditionDto(
                    c.getId(), c.getName(), c.getDescription(),
                    c.getDiagnosedOn(), c.getStatus(), c.getNotes(),
                    c.getCreatedAt(), c.getUpdatedAt()
            );
        }
    }

    public record MedicalConditionRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String name,

            @Size(max = 2000, message = "{validation.size}")
            String description,

            LocalDate diagnosedOn,

            @NotNull(message = "{validation.required}")
            ConditionStatus status,

            @Size(max = 2000, message = "{validation.size}")
            String notes
    ) {}

    public record PatientAllergyDto(
            UUID id,
            String substance,
            String reaction,
            AllergySeverity severity,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PatientAllergyDto from(PatientAllergy a) {
            return new PatientAllergyDto(
                    a.getId(), a.getSubstance(), a.getReaction(),
                    a.getSeverity(), a.getNotes(), a.getCreatedAt(), a.getUpdatedAt()
            );
        }
    }

    public record PatientAllergyRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String substance,

            @Size(max = 255, message = "{validation.size}")
            String reaction,

            @NotNull(message = "{validation.required}")
            AllergySeverity severity,

            @Size(max = 2000, message = "{validation.size}")
            String notes
    ) {}

    public record PatientMedicationDto(
            UUID id,
            String name,
            String dosage,
            String frequency,
            MedicationRoute route,
            LocalDate startDate,
            LocalDate endDate,
            String notes,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PatientMedicationDto from(PatientMedication m) {
            return new PatientMedicationDto(
                    m.getId(), m.getName(), m.getDosage(), m.getFrequency(),
                    m.getRoute(), m.getStartDate(), m.getEndDate(), m.getNotes(),
                    m.isActive(), m.getCreatedAt(), m.getUpdatedAt()
            );
        }
    }

    public record PatientMedicationRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String name,

            @NotBlank(message = "{validation.required}")
            @Size(max = 100, message = "{validation.size}")
            String dosage,

            @NotBlank(message = "{validation.required}")
            @Size(max = 100, message = "{validation.size}")
            String frequency,

            @NotNull(message = "{validation.required}")
            MedicationRoute route,

            LocalDate startDate,
            LocalDate endDate,

            @Size(max = 2000, message = "{validation.size}")
            String notes,

            Boolean active
    ) {}

    public record PatientClinicalSummaryDto(
            PatientProfileDto patient,
            List<MedicalConditionDto> conditions,
            List<PatientAllergyDto> allergies,
            List<PatientMedicationDto> medications
    ) {}
}
