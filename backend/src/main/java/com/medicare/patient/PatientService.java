package com.medicare.patient;

import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.security.AuthenticatedUser;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientService {

    private static final List<AppointmentStatus> CLINICAL_ACCESS_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.COMPLETED
    );

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final MedicalConditionRepository conditionRepository;
    private final PatientAllergyRepository allergyRepository;
    private final PatientMedicationRepository medicationRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final AuditService auditService;
    private final Clock clock;

    public PatientService(PatientRepository patientRepository,
                          UserRepository userRepository,
                          MedicalConditionRepository conditionRepository,
                          PatientAllergyRepository allergyRepository,
                          PatientMedicationRepository medicationRepository,
                          DoctorRepository doctorRepository,
                          AppointmentRepository appointmentRepository,
                          AuditService auditService,
                          Clock clock) {
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.conditionRepository = conditionRepository;
        this.allergyRepository = allergyRepository;
        this.medicationRepository = medicationRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PatientDtos.PatientProfileDto getMyProfile(UUID patientId) {
        Patient patient = patientRepository.findWithUserById(patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return PatientDtos.PatientProfileDto.from(patient.getUser(), patient);
    }

    @Transactional
    public PatientDtos.PatientProfileDto updateMyProfile(UUID patientId, PatientDtos.UpdatePatientProfileRequest req) {
        Patient patient = patientRepository.findWithUserById(patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        User user = patient.getUser();
        Instant now = clock.instant();

        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        if (req.preferredLanguage() != null) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        user.touch(now);
        userRepository.save(user);

        patient.setDateOfBirth(req.dateOfBirth());
        patient.setGender(req.gender());
        patient.setBloodType(req.bloodType());
        patient.setHeightCm(req.heightCm());
        patient.setWeightKg(req.weightKg());
        patient.setAddress(req.address());
        patient.setEmergencyContactName(req.emergencyContactName());
        patient.setEmergencyContactPhone(req.emergencyContactPhone());
        patient.touch(now);
        patientRepository.save(patient);

        return PatientDtos.PatientProfileDto.from(user, patient);
    }

    @Transactional(readOnly = true)
    public List<PatientDtos.MedicalConditionDto> listConditions(UUID patientId) {
        return conditionRepository.findAllByPatientIdOrderByCreatedAtDesc(patientId).stream()
                .map(PatientDtos.MedicalConditionDto::from)
                .toList();
    }

    @Transactional
    public PatientDtos.MedicalConditionDto createCondition(UUID patientId, PatientDtos.MedicalConditionRequest req) {
        Instant now = clock.instant();
        MedicalCondition cond = new MedicalCondition(
                patientId, req.name(), req.description(), req.diagnosedOn(), req.status(), req.notes(), now);
        return PatientDtos.MedicalConditionDto.from(conditionRepository.save(cond));
    }

    @Transactional
    public PatientDtos.MedicalConditionDto updateCondition(UUID patientId, UUID conditionId,
                                                           PatientDtos.MedicalConditionRequest req) {
        MedicalCondition cond = conditionRepository.findByIdAndPatientId(conditionId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        cond.setName(req.name());
        cond.setDescription(req.description());
        cond.setDiagnosedOn(req.diagnosedOn());
        cond.setStatus(req.status());
        cond.setNotes(req.notes());
        cond.touch(clock.instant());
        return PatientDtos.MedicalConditionDto.from(conditionRepository.save(cond));
    }

    @Transactional
    public void deleteCondition(UUID patientId, UUID conditionId) {
        MedicalCondition cond = conditionRepository.findByIdAndPatientId(conditionId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        conditionRepository.delete(cond);
    }

    @Transactional(readOnly = true)
    public List<PatientDtos.PatientAllergyDto> listAllergies(UUID patientId) {
        return allergyRepository.findAllByPatientIdOrderByCreatedAtDesc(patientId).stream()
                .map(PatientDtos.PatientAllergyDto::from)
                .toList();
    }

    @Transactional
    public PatientDtos.PatientAllergyDto createAllergy(UUID patientId, PatientDtos.PatientAllergyRequest req) {
        PatientAllergy allergy = new PatientAllergy(
                patientId, req.substance(), req.reaction(), req.severity(), req.notes(), clock.instant());
        return PatientDtos.PatientAllergyDto.from(allergyRepository.save(allergy));
    }

    @Transactional
    public PatientDtos.PatientAllergyDto updateAllergy(UUID patientId, UUID allergyId,
                                                       PatientDtos.PatientAllergyRequest req) {
        PatientAllergy allergy = allergyRepository.findByIdAndPatientId(allergyId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        allergy.setSubstance(req.substance());
        allergy.setReaction(req.reaction());
        allergy.setSeverity(req.severity());
        allergy.setNotes(req.notes());
        allergy.touch(clock.instant());
        return PatientDtos.PatientAllergyDto.from(allergyRepository.save(allergy));
    }

    @Transactional
    public void deleteAllergy(UUID patientId, UUID allergyId) {
        PatientAllergy allergy = allergyRepository.findByIdAndPatientId(allergyId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        allergyRepository.delete(allergy);
    }

    @Transactional(readOnly = true)
    public List<PatientDtos.PatientMedicationDto> listMedications(UUID patientId, Boolean active) {
        List<PatientMedication> list = (active == null)
                ? medicationRepository.findAllByPatientIdOrderByActiveDescCreatedAtDesc(patientId)
                : medicationRepository.findAllByPatientIdAndActiveOrderByCreatedAtDesc(patientId, active);
        return list.stream().map(PatientDtos.PatientMedicationDto::from).toList();
    }

    @Transactional
    public PatientDtos.PatientMedicationDto createMedication(UUID patientId, PatientDtos.PatientMedicationRequest req) {
        validateMedicationDates(req.startDate(), req.endDate());
        boolean isActive = req.active() == null || req.active();
        PatientMedication med = new PatientMedication(
                patientId, req.name(), req.dosage(), req.frequency(), req.route(),
                req.startDate(), req.endDate(), req.notes(), isActive, clock.instant());
        return PatientDtos.PatientMedicationDto.from(medicationRepository.save(med));
    }

    @Transactional
    public PatientDtos.PatientMedicationDto updateMedication(UUID patientId, UUID medicationId,
                                                             PatientDtos.PatientMedicationRequest req) {
        validateMedicationDates(req.startDate(), req.endDate());
        PatientMedication med = medicationRepository.findByIdAndPatientId(medicationId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        med.setName(req.name());
        med.setDosage(req.dosage());
        med.setFrequency(req.frequency());
        med.setRoute(req.route());
        med.setStartDate(req.startDate());
        med.setEndDate(req.endDate());
        med.setNotes(req.notes());
        if (req.active() != null) {
            med.setActive(req.active());
        }
        med.touch(clock.instant());
        return PatientDtos.PatientMedicationDto.from(medicationRepository.save(med));
    }

    @Transactional
    public void deleteMedication(UUID patientId, UUID medicationId) {
        PatientMedication med = medicationRepository.findByIdAndPatientId(medicationId, patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        medicationRepository.delete(med);
    }

    @Transactional
    public PatientDtos.PatientClinicalSummaryDto getClinicalSummary(UUID patientId, AuthenticatedUser viewer) {
        if (viewer.getRole() == Role.PATIENT) {
            if (!viewer.getUserId().equals(patientId)) {
                throw new ApiException(ErrorCode.FORBIDDEN);
            }
        } else if (viewer.getRole() == Role.DOCTOR) {
            Doctor doc = doctorRepository.findById(viewer.getUserId())
                    .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
            if (doc.getApprovalStatus() != ApprovalStatus.APPROVED) {
                throw new ApiException(ErrorCode.DOCTOR_NOT_APPROVED);
            }
            if (!appointmentRepository.existsByDoctorIdAndPatientIdAndStatusIn(
                    viewer.getUserId(), patientId, CLINICAL_ACCESS_STATUSES)) {
                throw new ApiException(ErrorCode.FORBIDDEN);
            }
        } else if (viewer.getRole() != Role.ADMIN) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        Patient patient = patientRepository.findWithUserById(patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (viewer.getRole() == Role.DOCTOR || viewer.getRole() == Role.ADMIN) {
            auditService.record(viewer.getUserId(), viewer.getRole().name(), AuditAction.MEDICAL_RECORD_ACCESSED,
                    "patient_clinical_summary", patientId, Map.of("patientId", patientId.toString()));
        }

        return new PatientDtos.PatientClinicalSummaryDto(
                PatientDtos.PatientProfileDto.from(patient.getUser(), patient),
                listConditions(patientId),
                listAllergies(patientId),
                listMedications(patientId, null)
        );
    }

    private void validateMedicationDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("endDate", "End date must not precede start date")));
        }
    }
}
