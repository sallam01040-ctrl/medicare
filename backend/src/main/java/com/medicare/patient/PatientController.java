package com.medicare.patient;

import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Patients", description = "Patient health profile, chronic conditions, allergies, medications, and clinical summary")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current patient profile and health demographics")
    public PatientDtos.PatientProfileDto getMyProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return patientService.getMyProfile(user.getUserId());
    }

    @PutMapping("/me")
    @Operation(summary = "Update current patient profile and health demographics")
    public PatientDtos.PatientProfileDto updateMyProfile(@AuthenticationPrincipal AuthenticatedUser user,
                                                         @Valid @RequestBody PatientDtos.UpdatePatientProfileRequest request) {
        return patientService.updateMyProfile(user.getUserId(), request);
    }

    @GetMapping("/me/conditions")
    @Operation(summary = "List patient chronic/medical conditions")
    public List<PatientDtos.MedicalConditionDto> listConditions(@AuthenticationPrincipal AuthenticatedUser user) {
        return patientService.listConditions(user.getUserId());
    }

    @PostMapping("/me/conditions")
    @Operation(summary = "Add a chronic/medical condition")
    public ResponseEntity<PatientDtos.MedicalConditionDto> createCondition(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PatientDtos.MedicalConditionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.createCondition(user.getUserId(), request));
    }

    @PutMapping("/me/conditions/{id}")
    @Operation(summary = "Update a chronic/medical condition")
    public PatientDtos.MedicalConditionDto updateCondition(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody PatientDtos.MedicalConditionRequest request) {
        return patientService.updateCondition(user.getUserId(), id, request);
    }

    @DeleteMapping("/me/conditions/{id}")
    @Operation(summary = "Delete a chronic/medical condition")
    public ResponseEntity<Void> deleteCondition(@AuthenticationPrincipal AuthenticatedUser user,
                                                @PathVariable UUID id) {
        patientService.deleteCondition(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/allergies")
    @Operation(summary = "List patient allergies")
    public List<PatientDtos.PatientAllergyDto> listAllergies(@AuthenticationPrincipal AuthenticatedUser user) {
        return patientService.listAllergies(user.getUserId());
    }

    @PostMapping("/me/allergies")
    @Operation(summary = "Add a patient allergy")
    public ResponseEntity<PatientDtos.PatientAllergyDto> createAllergy(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PatientDtos.PatientAllergyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.createAllergy(user.getUserId(), request));
    }

    @PutMapping("/me/allergies/{id}")
    @Operation(summary = "Update a patient allergy")
    public PatientDtos.PatientAllergyDto updateAllergy(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody PatientDtos.PatientAllergyRequest request) {
        return patientService.updateAllergy(user.getUserId(), id, request);
    }

    @DeleteMapping("/me/allergies/{id}")
    @Operation(summary = "Delete a patient allergy")
    public ResponseEntity<Void> deleteAllergy(@AuthenticationPrincipal AuthenticatedUser user,
                                              @PathVariable UUID id) {
        patientService.deleteAllergy(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/medications")
    @Operation(summary = "List patient medications")
    public List<PatientDtos.PatientMedicationDto> listMedications(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) Boolean active) {
        return patientService.listMedications(user.getUserId(), active);
    }

    @PostMapping("/me/medications")
    @Operation(summary = "Add a patient medication")
    public ResponseEntity<PatientDtos.PatientMedicationDto> createMedication(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PatientDtos.PatientMedicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.createMedication(user.getUserId(), request));
    }

    @PutMapping("/me/medications/{id}")
    @Operation(summary = "Update a patient medication")
    public PatientDtos.PatientMedicationDto updateMedication(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody PatientDtos.PatientMedicationRequest request) {
        return patientService.updateMedication(user.getUserId(), id, request);
    }

    @DeleteMapping("/me/medications/{id}")
    @Operation(summary = "Delete a patient medication")
    public ResponseEntity<Void> deleteMedication(@AuthenticationPrincipal AuthenticatedUser user,
                                                 @PathVariable UUID id) {
        patientService.deleteMedication(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{patientId}/clinical-summary")
    @Operation(summary = "Get authorized clinical summary for a patient (self, treating doctor, or admin)")
    public PatientDtos.PatientClinicalSummaryDto getClinicalSummary(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal AuthenticatedUser viewer) {
        return patientService.getClinicalSummary(patientId, viewer);
    }
}
