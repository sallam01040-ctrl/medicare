package com.medicare.appointment;

import com.medicare.patient.MedicationRoute;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    public record BookAppointmentRequest(
            @NotNull(message = "{validation.required}")
            UUID doctorId,

            @NotNull(message = "{validation.required}")
            Instant startAt,

            @NotBlank(message = "{validation.required}")
            @Size(min = 3, max = 200, message = "{validation.size}")
            String reason,

            @Size(max = 2000, message = "{validation.size}")
            String symptoms,

            LocalDate symptomsStartedOn,

            @Size(max = 2000, message = "{validation.size}")
            String notes
    ) {}

    public record RejectAppointmentRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 3, max = 500, message = "{validation.size}")
            String reason
    ) {}

    public record CancelAppointmentRequest(
            @Size(max = 500, message = "{validation.size}")
            String reason
    ) {}

    public record RescheduleAppointmentRequest(
            @NotNull(message = "{validation.required}")
            Instant newStartAt,

            @Size(max = 500, message = "{validation.size}")
            String reason
    ) {}

    public record AppointmentSummaryDto(
            UUID id,
            UUID patientId,
            String patientName,
            UUID doctorId,
            String doctorName,
            String specialtyNameEn,
            String specialtyNameAr,
            String clinicName,
            String doctorTimeZone,
            BigDecimal consultationFee,
            Instant startAt,
            Instant endAt,
            AppointmentStatus status,
            String reason,
            boolean hasVisitNote,
            boolean hasReview,
            Instant createdAt
    ) {}

    public record StatusHistoryDto(
            UUID id,
            String fromStatus,
            String toStatus,
            UUID changedBy,
            String reason,
            Instant oldStartAt,
            Instant newStartAt,
            Instant changedAt
    ) {
        public static StatusHistoryDto from(AppointmentStatusHistory h) {
            return new StatusHistoryDto(
                    h.getId(), h.getFromStatus(), h.getToStatus(), h.getChangedBy(),
                    h.getReason(), h.getOldStartAt(), h.getNewStartAt(), h.getChangedAt()
            );
        }
    }

    public record VisitNoteSummaryDto(
            UUID id,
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

    public record PrescriptionItemSummaryDto(
            UUID id,
            String medicationName,
            String dosage,
            String frequency,
            MedicationRoute route,
            Integer durationDays,
            String instructions
    ) {}

    public record PrescriptionSummaryDto(
            UUID id,
            String status,
            String notes,
            Instant issuedAt,
            List<PrescriptionItemSummaryDto> items
    ) {}

    public record ReviewSummaryDto(
            UUID id,
            int rating,
            String comment,
            Instant createdAt
    ) {}

    public record AppointmentDetailDto(
            UUID id,
            UUID patientId,
            String patientName,
            String patientEmail,
            String patientPhone,
            UUID doctorId,
            String doctorName,
            String specialtyNameEn,
            String specialtyNameAr,
            String clinicName,
            String clinicAddress,
            String doctorTimeZone,
            BigDecimal consultationFee,
            Instant startAt,
            Instant endAt,
            AppointmentStatus status,
            String reason,
            String symptoms,
            LocalDate symptomsStartedOn,
            String notes,
            String rejectionReason,
            String cancellationReason,
            CancelledBy cancelledBy,
            Instant createdAt,
            Instant updatedAt,
            List<StatusHistoryDto> history,
            VisitNoteSummaryDto visitNote,
            List<PrescriptionSummaryDto> prescriptions,
            ReviewSummaryDto review
    ) {}
}
