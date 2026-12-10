package com.medicare.doctor;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.medicare.specialty.Specialty;
import com.medicare.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class DoctorDtos {

    private DoctorDtos() {}

    public record DoctorSummaryDto(
            UUID id,
            String fullName,
            String clinicName,
            String clinicAddress,
            UUID specialtyId,
            String specialtyNameEn,
            String specialtyNameAr,
            int yearsOfExperience,
            BigDecimal consultationFee,
            ApprovalStatus approvalStatus,
            String timeZone,
            int slotDurationMinutes,
            boolean hasPhoto,
            double averageRating,
            long totalReviews
    ) {
        public static DoctorSummaryDto from(Doctor d, double avgRating, long totalReviews) {
            User u = d.getUser();
            Specialty s = d.getSpecialty();
            return new DoctorSummaryDto(
                    d.getUserId(),
                    u.getFullName(),
                    d.getClinicName(),
                    d.getClinicAddress(),
                    s.getId(),
                    s.getNameEn(),
                    s.getNameAr(),
                    d.getYearsOfExperience(),
                    d.getConsultationFee(),
                    d.getApprovalStatus(),
                    d.getTimeZone(),
                    d.getSlotDurationMinutes(),
                    u.getPhotoPath() != null,
                    avgRating,
                    totalReviews
            );
        }
    }

    public record PublicDoctorDetailDto(
            UUID id,
            String fullName,
            String bio,
            String clinicName,
            String clinicAddress,
            UUID specialtyId,
            String specialtyNameEn,
            String specialtyNameAr,
            int yearsOfExperience,
            BigDecimal consultationFee,
            String timeZone,
            int slotDurationMinutes,
            boolean hasPhoto,
            double averageRating,
            long totalReviews,
            List<DoctorScheduleDto> schedules
    ) {}

    public record MyDoctorProfileDto(
            UUID id,
            String email,
            String fullName,
            String phone,
            String preferredLanguage,
            String licenseNumber,
            String bio,
            String clinicName,
            String clinicAddress,
            UUID specialtyId,
            String specialtyNameEn,
            String specialtyNameAr,
            int yearsOfExperience,
            BigDecimal consultationFee,
            ApprovalStatus approvalStatus,
            String rejectionReason,
            String timeZone,
            int slotDurationMinutes,
            boolean hasPhoto,
            double averageRating,
            long totalReviews,
            Instant createdAt
    ) {}

    public record UpdateDoctorProfileRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 150, message = "{validation.size}")
            String fullName,

            @Size(max = 40, message = "{validation.size}")
            String phone,

            @Pattern(regexp = "^(en|ar)$", message = "{validation.size}")
            String preferredLanguage,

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

            @NotBlank(message = "{validation.required}")
            @Size(max = 64, message = "{validation.size}")
            String timeZone,

            @Min(value = 10, message = "{validation.size}")
            @Max(value = 120, message = "{validation.size}")
            int slotDurationMinutes
    ) {}

    public record DoctorScheduleDto(
            UUID id,
            int dayOfWeek,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
            LocalTime startTime,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
            LocalTime endTime
    ) {
        public static DoctorScheduleDto from(DoctorSchedule s) {
            return new DoctorScheduleDto(s.getId(), s.getDayOfWeek(), s.getStartTime(), s.getEndTime());
        }
    }

    public record DoctorScheduleBlockRequest(
            @Min(value = 1, message = "{validation.size}")
            @Max(value = 7, message = "{validation.size}")
            int dayOfWeek,

            @NotNull(message = "{validation.required}")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
            LocalTime startTime,

            @NotNull(message = "{validation.required}")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
            LocalTime endTime
    ) {}

    public record UpdateDoctorSchedulesRequest(
            @NotNull(message = "{validation.required}")
            List<@Valid DoctorScheduleBlockRequest> schedules
    ) {}

    public record DoctorTimeOffDto(
            UUID id,
            Instant startAt,
            Instant endAt,
            String reason,
            Instant createdAt
    ) {
        public static DoctorTimeOffDto from(DoctorTimeOff t) {
            return new DoctorTimeOffDto(t.getId(), t.getStartAt(), t.getEndAt(), t.getReason(), t.getCreatedAt());
        }
    }

    public record CreateTimeOffRequest(
            @NotNull(message = "{validation.required}")
            Instant startAt,

            @NotNull(message = "{validation.required}")
            Instant endAt,

            @Size(max = 300, message = "{validation.size}")
            String reason
    ) {}

    public record AvailableSlotDto(
            Instant startAt,
            Instant endAt,
            String localDate,
            String localStartTime,
            String localEndTime
    ) {}

    public record DoctorSlotsResponse(
            UUID doctorId,
            String timeZone,
            int slotDurationMinutes,
            List<AvailableSlotDto> slots
    ) {}
}
