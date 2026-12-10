package com.medicare.clinical;

import com.medicare.patient.MedicationRoute;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ClinicalDtos {

    private ClinicalDtos() {}

    public record VisitNoteDto(
            UUID id,
            UUID appointmentId,
            UUID doctorId,
            String doctorName,
            String specialtyNameEn,
            String specialtyNameAr,
            UUID patientId,
            String patientName,
            Instant appointmentStartAt,
            String chiefComplaint,
            String diagnosis,
            String examination,
            String assessment,
            String plan,
            String vitalsBp,
            Integer vitalsHeartRate,
            BigDecimal vitalsTemperatureC,
            LocalDate followUpDate,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record UpsertVisitNoteRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 4000, message = "{validation.size}")
            String chiefComplaint,

            @Size(max = 300, message = "{validation.size}")
            String diagnosis,

            @Size(max = 4000, message = "{validation.size}")
            String examination,

            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 4000, message = "{validation.size}")
            String assessment,

            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 4000, message = "{validation.size}")
            String plan,

            @Size(max = 30, message = "{validation.size}")
            String vitalsBp,

            @Min(value = 20, message = "{validation.size}")
            @Max(value = 300, message = "{validation.size}")
            Integer vitalsHeartRate,

            @DecimalMin(value = "30.0", message = "{validation.size}")
            @DecimalMax(value = "45.0", message = "{validation.size}")
            BigDecimal vitalsTemperatureC,

            LocalDate followUpDate
    ) {}

    public record PrescriptionItemDto(
            UUID id,
            String medicationName,
            String dosage,
            String frequency,
            MedicationRoute route,
            Integer durationDays,
            String instructions,
            int position
    ) {
        public static PrescriptionItemDto from(PrescriptionItem item) {
            return new PrescriptionItemDto(
                    item.getId(),
                    item.getMedicationName(),
                    item.getDosage(),
                    item.getFrequency(),
                    item.getRoute(),
                    item.getDurationDays(),
                    item.getInstructions(),
                    item.getPosition()
            );
        }
    }

    public record PrescriptionItemRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String medicationName,

            @NotBlank(message = "{validation.required}")
            @Size(max = 100, message = "{validation.size}")
            String dosage,

            @NotBlank(message = "{validation.required}")
            @Size(max = 100, message = "{validation.size}")
            String frequency,

            @NotNull(message = "{validation.required}")
            MedicationRoute route,

            @Min(value = 1, message = "{validation.positive}")
            @Max(value = 3650, message = "{validation.size}")
            Integer durationDays,

            @Size(max = 2000, message = "{validation.size}")
            String instructions
    ) {}

    public record PrescriptionDto(
            UUID id,
            UUID appointmentId,
            UUID doctorId,
            String doctorName,
            String specialtyNameEn,
            String specialtyNameAr,
            UUID patientId,
            String patientName,
            String notes,
            PrescriptionStatus status,
            Instant issuedAt,
            Instant updatedAt,
            List<PrescriptionItemDto> items
    ) {}

    public record SavePrescriptionRequest(
            @Size(max = 2000, message = "{validation.size}")
            String notes,

            @NotEmpty(message = "{validation.required}")
            List<@Valid PrescriptionItemRequest> items
    ) {}
}
