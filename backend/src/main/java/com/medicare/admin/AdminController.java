package com.medicare.admin;

import com.medicare.appointment.AppointmentDtos;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.web.PageResponse;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.security.AuthenticatedUser;
import com.medicare.user.Role;
import com.medicare.user.UserDto;
import com.medicare.user.UserStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Platform analytics, user/admin management, doctor approvals, global appointments, and audit logs")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get platform KPI metrics, status distribution, and growth charts")
    public AdminDtos.DashboardResponse getDashboard() {
        return adminService.getDashboard();
    }

    @GetMapping("/users")
    @Operation(summary = "Search and filter platform users")
    public PageResponse<UserDto> listUsers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return adminService.listUsers(query, role, status, page, size);
    }

    @PostMapping("/users/admins")
    @Operation(summary = "Create a new administrator account")
    public ResponseEntity<UserDto> createAdmin(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody AdminDtos.CreateAdminRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createAdmin(admin.getUserId(), request));
    }

    @PostMapping("/users/{id}/activate")
    @Operation(summary = "Activate a user account")
    public UserDto activateUser(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable UUID id) {
        return adminService.activateUser(admin.getUserId(), id);
    }

    @PostMapping("/users/{id}/deactivate")
    @Operation(summary = "Deactivate a user account and revoke active refresh tokens")
    public UserDto deactivateUser(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable UUID id) {
        return adminService.deactivateUser(admin.getUserId(), id);
    }

    @GetMapping("/doctors")
    @Operation(summary = "List and filter doctors across approval statuses")
    public PageResponse<AdminDtos.AdminDoctorDto> listDoctors(
            @RequestParam(required = false) ApprovalStatus approvalStatus,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return adminService.listDoctors(approvalStatus, query, page, size);
    }

    @PostMapping("/doctors/{id}/approve")
    @Operation(summary = "Approve a pending or rejected doctor application")
    public AdminDtos.AdminDoctorDto approveDoctor(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable UUID id) {
        return adminService.approveDoctor(admin.getUserId(), id);
    }

    @PostMapping("/doctors/{id}/reject")
    @Operation(summary = "Reject a doctor application with reason")
    public AdminDtos.AdminDoctorDto rejectDoctor(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @Valid @RequestBody AdminDtos.RejectDoctorRequest request
    ) {
        return adminService.rejectDoctor(admin.getUserId(), id, request);
    }

    @PutMapping("/doctors/{id}")
    @Operation(summary = "Update doctor administrative details and specialty")
    public AdminDtos.AdminDoctorDto updateDoctor(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @Valid @RequestBody AdminDtos.AdminUpdateDoctorRequest request
    ) {
        return adminService.updateDoctor(admin.getUserId(), id, request);
    }

    @GetMapping("/appointments")
    @Operation(summary = "Search and filter appointments platform-wide")
    public PageResponse<AppointmentDtos.AppointmentSummaryDto> listAppointments(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) UUID doctorId,
            @RequestParam(required = false) UUID patientId,
            @RequestParam(required = false) Instant fromAt,
            @RequestParam(required = false) Instant toAt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return adminService.listAppointments(status, doctorId, patientId, fromAt, toAt, page, size);
    }

    @PostMapping("/appointments/{id}/cancel")
    @Operation(summary = "Cancel an active appointment as administrator")
    public AppointmentDtos.AppointmentDetailDto cancelAppointment(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) AppointmentDtos.CancelAppointmentRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        return adminService.cancelAppointment(id, admin, reason);
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Query system security and clinical access audit logs")
    public PageResponse<AdminDtos.AuditLogDto> listAuditLogs(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return adminService.listAuditLogs(action, actorId, page, size);
    }
}
