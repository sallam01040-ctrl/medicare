package com.medicare.specialty;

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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Specialties", description = "Medical specialties directory and administration")
public class SpecialtyController {

    private final SpecialtyService specialtyService;

    public SpecialtyController(SpecialtyService specialtyService) {
        this.specialtyService = specialtyService;
    }

    @GetMapping("/api/v1/specialties")
    @Operation(summary = "List active medical specialties (public)")
    public List<SpecialtyDtos.SpecialtyDto> listActive() {
        return specialtyService.listActive();
    }

    @GetMapping("/api/v1/admin/specialties")
    @Operation(summary = "List all medical specialties including inactive (Admin)")
    public List<SpecialtyDtos.SpecialtyDto> listAll() {
        return specialtyService.listAll();
    }

    @PostMapping("/api/v1/admin/specialties")
    @Operation(summary = "Create a new medical specialty (Admin)")
    public ResponseEntity<SpecialtyDtos.SpecialtyDto> create(@AuthenticationPrincipal AuthenticatedUser admin,
                                                             @Valid @RequestBody SpecialtyDtos.SpecialtyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(specialtyService.create(admin.getUserId(), request));
    }

    @PutMapping("/api/v1/admin/specialties/{id}")
    @Operation(summary = "Update a medical specialty (Admin)")
    public SpecialtyDtos.SpecialtyDto update(@AuthenticationPrincipal AuthenticatedUser admin,
                                             @PathVariable UUID id,
                                             @Valid @RequestBody SpecialtyDtos.SpecialtyRequest request) {
        return specialtyService.update(admin.getUserId(), id, request);
    }

    @DeleteMapping("/api/v1/admin/specialties/{id}")
    @Operation(summary = "Delete an unused medical specialty (Admin)")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser admin,
                                       @PathVariable UUID id) {
        specialtyService.delete(admin.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
