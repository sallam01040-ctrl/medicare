package com.medicare.clinical;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Clinical Records", description = "Visit notes, diagnoses, vitals, and electronic prescriptions")
public class ClinicalController {

    private final ClinicalRecordService clinicalRecordService;

    public ClinicalController(ClinicalRecordService clinicalRecordService) {
        this.clinicalRecordService = clinicalRecordService;
    }

    @PutMapping("/api/v1/appointments/{appointmentId}/visit-note")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Create or update clinical visit note, diagnosis, and vitals for an encounter")
    public ClinicalDtos.VisitNoteDto upsertVisitNote(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ClinicalDtos.UpsertVisitNoteRequest request
    ) {
        return clinicalRecordService.upsertVisitNote(appointmentId, user.getUserId(), request);
    }

    @GetMapping("/api/v1/appointments/{appointmentId}/visit-note")
    @Operation(summary = "Get visit note for an appointment (patient owner, doctor owner, or admin)")
    public ClinicalDtos.VisitNoteDto getVisitNote(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return clinicalRecordService.getVisitNote(appointmentId, user);
    }

    @GetMapping("/api/v1/patients/me/visit-notes")
    @Operation(summary = "List authenticated patient's visit notes and diagnoses")
    public List<ClinicalDtos.VisitNoteDto> listMyVisitNotes(@AuthenticationPrincipal AuthenticatedUser user) {
        return clinicalRecordService.listMyVisitNotes(user.getUserId());
    }

    @PostMapping("/api/v1/appointments/{appointmentId}/prescriptions")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Issue a new prescription for an appointment")
    public ResponseEntity<ClinicalDtos.PrescriptionDto> createPrescription(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ClinicalDtos.SavePrescriptionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(clinicalRecordService.createPrescription(appointmentId, user.getUserId(), request));
    }

    @PutMapping("/api/v1/prescriptions/{id}")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Update an active prescription (Doctor)")
    public ClinicalDtos.PrescriptionDto updatePrescription(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ClinicalDtos.SavePrescriptionRequest request
    ) {
        return clinicalRecordService.updatePrescription(id, user.getUserId(), request);
    }

    @PostMapping("/api/v1/prescriptions/{id}/cancel")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Cancel an active prescription (Doctor)")
    public ClinicalDtos.PrescriptionDto cancelPrescription(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return clinicalRecordService.cancelPrescription(id, user.getUserId());
    }

    @GetMapping("/api/v1/prescriptions/{id}")
    @Operation(summary = "Get a prescription by ID (patient owner, doctor owner, or admin)")
    public ClinicalDtos.PrescriptionDto getPrescription(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return clinicalRecordService.getPrescription(id, user);
    }

    @GetMapping("/api/v1/patients/me/prescriptions")
    @Operation(summary = "List authenticated patient's prescriptions")
    public List<ClinicalDtos.PrescriptionDto> listMyPrescriptions(@AuthenticationPrincipal AuthenticatedUser user) {
        return clinicalRecordService.listMyPrescriptions(user.getUserId());
    }
}
