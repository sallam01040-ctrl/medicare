package com.medicare.appointment;

import com.medicare.common.web.PageResponse;
import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments", description = "Appointment booking, lifecycle transitions, rescheduling, and conflict prevention")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    @Operation(summary = "Book a new appointment slot (Patient)")
    public ResponseEntity<AppointmentDtos.AppointmentDetailDto> book(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AppointmentDtos.BookAppointmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.bookAppointment(user.getUserId(), request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR')")
    @Operation(summary = "List appointments for the authenticated patient or doctor")
    public PageResponse<AppointmentDtos.AppointmentSummaryDto> listMine(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "all") String view,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return appointmentService.listMyAppointments(user, view, status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get detailed appointment view including timeline, visit note, prescriptions, and review")
    public AppointmentDtos.AppointmentDetailDto getDetail(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return appointmentService.getAppointmentDetail(id, user);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Confirm a pending appointment request (Approved Doctor)")
    public AppointmentDtos.AppointmentDetailDto confirm(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return appointmentService.confirm(id, user.getUserId());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Reject a pending appointment request with reason (Approved Doctor)")
    public AppointmentDtos.AppointmentDetailDto reject(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AppointmentDtos.RejectAppointmentRequest request
    ) {
        return appointmentService.reject(id, user.getUserId(), request);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an active appointment (Patient before cutoff, Doctor, or Admin)")
    public AppointmentDtos.AppointmentDetailDto cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody(required = false) AppointmentDtos.CancelAppointmentRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        return appointmentService.cancel(id, user, reason);
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize("hasRole('PATIENT')")
    @Operation(summary = "Reschedule an active appointment before cutoff (Patient)")
    public AppointmentDtos.AppointmentDetailDto reschedule(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AppointmentDtos.RescheduleAppointmentRequest request
    ) {
        return appointmentService.reschedule(id, user.getUserId(), request);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Mark a confirmed appointment as completed (Approved Doctor, after start time)")
    public AppointmentDtos.AppointmentDetailDto complete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return appointmentService.complete(id, user.getUserId());
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Mark a confirmed appointment as no-show (Approved Doctor, after start time)")
    public AppointmentDtos.AppointmentDetailDto noShow(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return appointmentService.markNoShow(id, user.getUserId());
    }
}
