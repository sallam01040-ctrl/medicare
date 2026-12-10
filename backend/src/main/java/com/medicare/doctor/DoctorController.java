package com.medicare.doctor;

import com.medicare.common.storage.PhotoStorageService;
import com.medicare.common.web.PageResponse;
import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/doctors")
@Tag(name = "Doctors", description = "Public doctor search, slot availability, and doctor schedule management")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @GetMapping
    @Operation(summary = "Search and filter approved doctors (public)")
    public PageResponse<DoctorDtos.DoctorSummaryDto> searchDoctors(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) UUID specialtyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate availableDate,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) BigDecimal maxFee,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return doctorService.searchPublicDoctors(query, specialtyId, availableDate, minRating, maxFee, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get public doctor profile and weekly working schedule")
    public DoctorDtos.PublicDoctorDetailDto getPublicDoctor(@PathVariable UUID id) {
        return doctorService.getPublicDoctor(id);
    }

    @GetMapping("/{id}/slots")
    @Operation(summary = "Compute bookable time slots for an approved doctor")
    public DoctorDtos.DoctorSlotsResponse getDoctorSlots(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return doctorService.getPublicDoctorSlots(id, from, to);
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Get public profile photo for an approved active doctor")
    public ResponseEntity<org.springframework.core.io.Resource> getDoctorPhoto(@PathVariable UUID id) {
        PhotoStorageService.StoredPhoto stored = doctorService.loadPublicDoctorPhoto(id);
        return ResponseEntity.ok()
                .contentType(stored.mediaType())
                .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
                .body(stored.resource());
    }

    @GetMapping("/me")
    @Operation(summary = "Get current doctor profile")
    public DoctorDtos.MyDoctorProfileDto getMyProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return doctorService.getMyProfile(user.getUserId());
    }

    @PutMapping("/me")
    @Operation(summary = "Update current doctor profile and clinic settings")
    public DoctorDtos.MyDoctorProfileDto updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DoctorDtos.UpdateDoctorProfileRequest request
    ) {
        return doctorService.updateMyProfile(user.getUserId(), request);
    }

    @GetMapping("/me/schedules")
    @Operation(summary = "Get current doctor weekly schedule blocks")
    public List<DoctorDtos.DoctorScheduleDto> getMySchedules(@AuthenticationPrincipal AuthenticatedUser user) {
        return doctorService.getMySchedules(user.getUserId());
    }

    @PutMapping("/me/schedules")
    @Operation(summary = "Replace current doctor weekly schedule blocks (requires APPROVED status)")
    public List<DoctorDtos.DoctorScheduleDto> replaceMySchedules(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DoctorDtos.UpdateDoctorSchedulesRequest request
    ) {
        return doctorService.replaceMySchedules(user.getUserId(), request);
    }

    @GetMapping("/me/time-off")
    @Operation(summary = "List current doctor time-off blocks")
    public List<DoctorDtos.DoctorTimeOffDto> getMyTimeOff(@AuthenticationPrincipal AuthenticatedUser user) {
        return doctorService.getMyTimeOff(user.getUserId());
    }

    @PostMapping("/me/time-off")
    @Operation(summary = "Create a time-off block (requires APPROVED status)")
    public ResponseEntity<DoctorDtos.DoctorTimeOffDto> createMyTimeOff(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DoctorDtos.CreateTimeOffRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(doctorService.createMyTimeOff(user.getUserId(), request));
    }

    @DeleteMapping("/me/time-off/{timeOffId}")
    @Operation(summary = "Delete a time-off block")
    public ResponseEntity<Void> deleteMyTimeOff(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID timeOffId
    ) {
        doctorService.deleteMyTimeOff(user.getUserId(), timeOffId);
        return ResponseEntity.noContent().build();
    }
}
