package com.medicare.admin;

import com.medicare.common.audit.AuditAction;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.user.Role;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class AdminDtos {

    private AdminDtos() {}

    public record MonthlyGrowthPoint(String month, long patients, long doctors, long admins) {}

    public record DailyActivityPoint(String date, long count) {}

    public record DashboardResponse(
            long totalUsers,
            long totalPatients,
            long totalDoctors,
            long approvedDoctors,
            long pendingDoctors,
            long rejectedDoctors,
            long totalAppointments,
            long activeSpecialties,
            Map<String, Long> appointmentsByStatus,
            java.util.List<MonthlyGrowthPoint> monthlyUserGrowth,
            java.util.List<DailyActivityPoint> dailyAppointmentActivity
    ) {}

    public record CreateAdminRequest(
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
            String preferredLanguage
    ) {}

    public record AdminDoctorDto(
            UUID id,
            String email,
            String fullName,
            String phone,
            com.medicare.user.UserStatus userStatus,
            UUID specialtyId,
            String specialtyNameEn,
            String specialtyNameAr,
            String licenseNumber,
            String bio,
            int yearsOfExperience,
            BigDecimal consultationFee,
            String clinicName,
            String clinicAddress,
            ApprovalStatus approvalStatus,
            String rejectionReason,
            Instant approvedAt,
            String timeZone,
            int slotDurationMinutes,
            boolean hasPhoto,
            double averageRating,
            long totalReviews,
            Instant createdAt
    ) {}

    public record RejectDoctorRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 3, max = 500, message = "{validation.size}")
            String reason
    ) {}

    public record AdminUpdateDoctorRequest(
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

            @NotBlank(message = "{validation.required}")
            @Size(max = 64, message = "{validation.size}")
            String timeZone,

            @Min(value = 10, message = "{validation.size}")
            @Max(value = 120, message = "{validation.size}")
            int slotDurationMinutes
    ) {}

    public record AuditLogDto(
            UUID id,
            UUID actorId,
            String actorRole,
            AuditAction action,
            String entityType,
            UUID entityId,
            String details,
            String ipAddress,
            Instant createdAt
    ) {}
}
