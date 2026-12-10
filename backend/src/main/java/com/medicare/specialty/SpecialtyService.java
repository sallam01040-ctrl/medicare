package com.medicare.specialty;

import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.doctor.DoctorRepository;
import com.medicare.user.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SpecialtyService {

    private final SpecialtyRepository specialtyRepository;
    private final DoctorRepository doctorRepository;
    private final AuditService auditService;
    private final Clock clock;

    public SpecialtyService(SpecialtyRepository specialtyRepository,
                            DoctorRepository doctorRepository,
                            AuditService auditService,
                            Clock clock) {
        this.specialtyRepository = specialtyRepository;
        this.doctorRepository = doctorRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SpecialtyDtos.SpecialtyDto> listActive() {
        return specialtyRepository.findAllByActiveTrueOrderByNameEnAsc().stream()
                .map(SpecialtyDtos.SpecialtyDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SpecialtyDtos.SpecialtyDto> listAll() {
        return specialtyRepository.findAllByOrderByNameEnAsc().stream()
                .map(SpecialtyDtos.SpecialtyDto::from)
                .toList();
    }

    @Transactional
    public SpecialtyDtos.SpecialtyDto create(UUID adminId, SpecialtyDtos.SpecialtyRequest request) {
        String nameEn = request.nameEn().trim();
        String nameAr = request.nameAr().trim();
        if (specialtyRepository.existsByNameEnIgnoreCase(nameEn)
                || specialtyRepository.existsByNameArIgnoreCase(nameAr)) {
            throw new ApiException(ErrorCode.SPECIALTY_EXISTS);
        }
        Instant now = clock.instant();
        boolean active = request.active() == null || request.active();
        Specialty specialty = new Specialty(nameEn, nameAr, request.descriptionEn(), request.descriptionAr(), active, now);
        specialty = specialtyRepository.save(specialty);
        auditService.record(adminId, Role.ADMIN.name(), AuditAction.SPECIALTY_CREATED,
                "specialty", specialty.getId(), Map.of("nameEn", nameEn));
        return SpecialtyDtos.SpecialtyDto.from(specialty);
    }

    @Transactional
    public SpecialtyDtos.SpecialtyDto update(UUID adminId, UUID id, SpecialtyDtos.SpecialtyRequest request) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        String nameEn = request.nameEn().trim();
        String nameAr = request.nameAr().trim();
        if (specialtyRepository.existsByNameEnIgnoreCaseAndIdNot(nameEn, id)
                || specialtyRepository.existsByNameArIgnoreCaseAndIdNot(nameAr, id)) {
            throw new ApiException(ErrorCode.SPECIALTY_EXISTS);
        }
        specialty.setNameEn(nameEn);
        specialty.setNameAr(nameAr);
        specialty.setDescriptionEn(request.descriptionEn());
        specialty.setDescriptionAr(request.descriptionAr());
        if (request.active() != null) {
            specialty.setActive(request.active());
        }
        specialty.touch(clock.instant());
        specialty = specialtyRepository.save(specialty);
        auditService.record(adminId, Role.ADMIN.name(), AuditAction.SPECIALTY_UPDATED,
                "specialty", specialty.getId(), Map.of("nameEn", nameEn, "active", specialty.isActive()));
        return SpecialtyDtos.SpecialtyDto.from(specialty);
    }

    @Transactional
    public void delete(UUID adminId, UUID id) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doctorRepository.existsBySpecialtyId(id)) {
            throw new ApiException(ErrorCode.SPECIALTY_IN_USE);
        }
        specialtyRepository.delete(specialty);
        auditService.record(adminId, Role.ADMIN.name(), AuditAction.SPECIALTY_DELETED,
                "specialty", id, Map.of("nameEn", specialty.getNameEn()));
    }
}
