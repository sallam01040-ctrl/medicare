package com.medicare.clinical;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.notification.NotificationService;
import com.medicare.notification.NotificationType;
import com.medicare.security.AuthenticatedUser;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ClinicalRecordService {

    private final VisitNoteRepository visitNoteRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;

    public ClinicalRecordService(VisitNoteRepository visitNoteRepository,
                                 PrescriptionRepository prescriptionRepository,
                                 AppointmentRepository appointmentRepository,
                                 DoctorRepository doctorRepository,
                                 UserRepository userRepository,
                                 NotificationService notificationService,
                                 AuditService auditService,
                                 Clock clock) {
        this.visitNoteRepository = visitNoteRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public ClinicalDtos.VisitNoteDto upsertVisitNote(UUID appointmentId, UUID doctorId,
                                                     ClinicalDtos.UpsertVisitNoteRequest req) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        assertEncounterReady(appt);

        Instant now = clock.instant();
        VisitNote note = visitNoteRepository.findByAppointmentId(appointmentId)
                .orElseGet(() -> new VisitNote(
                        appointmentId,
                        doctorId,
                        appt.getPatientId(),
                        req.chiefComplaint().trim(),
                        req.examination(),
                        req.assessment().trim(),
                        req.plan().trim(),
                        now
                ));

        note.setChiefComplaint(req.chiefComplaint().trim());
        note.setDiagnosis(req.diagnosis() != null && !req.diagnosis().isBlank() ? req.diagnosis().trim() : null);
        note.setExamination(req.examination());
        note.setAssessment(req.assessment().trim());
        note.setPlan(req.plan().trim());
        note.setVitalsBp(req.vitalsBp() != null && !req.vitalsBp().isBlank() ? req.vitalsBp().trim() : null);
        note.setVitalsHeartRate(req.vitalsHeartRate());
        note.setVitalsTemperatureC(req.vitalsTemperatureC());
        note.setFollowUpDate(req.followUpDate());
        note.touch(now);
        note = visitNoteRepository.save(note);

        User patient = userRepository.findById(appt.getPatientId()).orElse(null);
        return toVisitNoteDto(note, doctor, patient, appt.getStartAt());
    }

    @Transactional
    public ClinicalDtos.VisitNoteDto getVisitNote(UUID appointmentId, AuthenticatedUser viewer) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        assertCanAccessAppointmentClinical(appt, viewer);

        VisitNote note = visitNoteRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (viewer.getRole() == Role.DOCTOR || viewer.getRole() == Role.ADMIN) {
            auditService.record(viewer.getUserId(), viewer.getRole().name(), AuditAction.MEDICAL_RECORD_ACCESSED,
                    "visit_note", note.getId(), Map.of("patientId", appt.getPatientId().toString()));
        }

        Doctor doctor = doctorRepository.findWithUserAndSpecialtyById(appt.getDoctorId()).orElse(null);
        User patient = userRepository.findById(appt.getPatientId()).orElse(null);
        return toVisitNoteDto(note, doctor, patient, appt.getStartAt());
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.VisitNoteDto> listMyVisitNotes(UUID patientId) {
        List<VisitNote> notes = visitNoteRepository.findAllByPatientIdOrderByCreatedAtDesc(patientId);
        if (notes.isEmpty()) {
            return List.of();
        }
        Set<UUID> docIds = new HashSet<>();
        Set<UUID> apptIds = new HashSet<>();
        for (VisitNote n : notes) {
            docIds.add(n.getDoctorId());
            apptIds.add(n.getAppointmentId());
        }
        Map<UUID, Doctor> doctors = new HashMap<>();
        docIds.forEach(id -> doctorRepository.findWithUserAndSpecialtyById(id).ifPresent(d -> doctors.put(id, d)));
        Map<UUID, Appointment> appts = new HashMap<>();
        appointmentRepository.findAllById(apptIds).forEach(a -> appts.put(a.getId(), a));
        User patient = userRepository.findById(patientId).orElse(null);

        return notes.stream().map(n -> {
            Appointment appt = appts.get(n.getAppointmentId());
            return toVisitNoteDto(n, doctors.get(n.getDoctorId()), patient, appt != null ? appt.getStartAt() : null);
        }).toList();
    }

    @Transactional
    public ClinicalDtos.PrescriptionDto createPrescription(UUID appointmentId, UUID doctorId,
                                                             ClinicalDtos.SavePrescriptionRequest req) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        assertEncounterReady(appt);

        Instant now = clock.instant();
        Prescription rx = new Prescription(appointmentId, doctorId, appt.getPatientId(), req.notes(), now);
        replaceItems(rx, req.items());
        rx = prescriptionRepository.save(rx);

        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.PRESCRIPTION_CREATED,
                "prescription", rx.getId(), Map.of("appointmentId", appointmentId.toString()));
        notificationService.notifyUser(
                appt.getPatientId(),
                NotificationType.PRESCRIPTION_ISSUED,
                appointmentId,
                Map.of("doctorName", doctor.getUser().getFullName())
        );

        User patient = userRepository.findById(appt.getPatientId()).orElse(null);
        return toPrescriptionDto(rx, doctor, patient);
    }

    @Transactional
    public ClinicalDtos.PrescriptionDto updatePrescription(UUID prescriptionId, UUID doctorId,
                                                             ClinicalDtos.SavePrescriptionRequest req) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Prescription rx = prescriptionRepository.findWithItemsById(prescriptionId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!rx.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (rx.getStatus() != PrescriptionStatus.ACTIVE) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        rx.setNotes(req.notes());
        replaceItems(rx, req.items());
        rx.touch(clock.instant());
        rx = prescriptionRepository.save(rx);

        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.PRESCRIPTION_UPDATED,
                "prescription", rx.getId(), Map.of());
        User patient = userRepository.findById(rx.getPatientId()).orElse(null);
        return toPrescriptionDto(rx, doctor, patient);
    }

    @Transactional
    public ClinicalDtos.PrescriptionDto cancelPrescription(UUID prescriptionId, UUID doctorId) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Prescription rx = prescriptionRepository.findWithItemsById(prescriptionId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!rx.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (rx.getStatus() == PrescriptionStatus.CANCELLED) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        rx.setStatus(PrescriptionStatus.CANCELLED);
        rx.touch(clock.instant());
        rx = prescriptionRepository.save(rx);

        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.PRESCRIPTION_CANCELLED,
                "prescription", rx.getId(), Map.of());
        User patient = userRepository.findById(rx.getPatientId()).orElse(null);
        return toPrescriptionDto(rx, doctor, patient);
    }

    @Transactional
    public ClinicalDtos.PrescriptionDto getPrescription(UUID prescriptionId, AuthenticatedUser viewer) {
        Prescription rx = prescriptionRepository.findWithItemsById(prescriptionId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (viewer.getRole() == Role.PATIENT && !rx.getPatientId().equals(viewer.getUserId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        } else if (viewer.getRole() == Role.DOCTOR && !rx.getDoctorId().equals(viewer.getUserId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        if (viewer.getRole() == Role.DOCTOR || viewer.getRole() == Role.ADMIN) {
            auditService.record(viewer.getUserId(), viewer.getRole().name(), AuditAction.MEDICAL_RECORD_ACCESSED,
                    "prescription", rx.getId(), Map.of("patientId", rx.getPatientId().toString()));
        }

        Doctor doctor = doctorRepository.findWithUserAndSpecialtyById(rx.getDoctorId()).orElse(null);
        User patient = userRepository.findById(rx.getPatientId()).orElse(null);
        return toPrescriptionDto(rx, doctor, patient);
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.PrescriptionDto> listMyPrescriptions(UUID patientId) {
        List<Prescription> list = prescriptionRepository.findAllByPatientIdOrderByIssuedAtDesc(patientId);
        if (list.isEmpty()) {
            return List.of();
        }
        Set<UUID> docIds = new HashSet<>();
        list.forEach(p -> docIds.add(p.getDoctorId()));
        Map<UUID, Doctor> doctors = new HashMap<>();
        docIds.forEach(id -> doctorRepository.findWithUserAndSpecialtyById(id).ifPresent(d -> doctors.put(id, d)));
        User patient = userRepository.findById(patientId).orElse(null);

        return list.stream().map(rx -> toPrescriptionDto(rx, doctors.get(rx.getDoctorId()), patient)).toList();
    }

    private void replaceItems(Prescription rx, List<ClinicalDtos.PrescriptionItemRequest> reqItems) {
        rx.getItems().clear();
        for (int i = 0; i < reqItems.size(); i++) {
            ClinicalDtos.PrescriptionItemRequest item = reqItems.get(i);
            rx.getItems().add(new PrescriptionItem(
                    rx,
                    item.medicationName(),
                    item.dosage(),
                    item.frequency(),
                    item.route(),
                    item.durationDays(),
                    item.instructions(),
                    i
            ));
        }
    }

    private void assertEncounterReady(Appointment appt) {
        if (appt.getStatus() != AppointmentStatus.CONFIRMED && appt.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
        if (clock.instant().isBefore(appt.getStartAt())) {
            throw new ApiException(ErrorCode.APPOINTMENT_NOT_STARTED);
        }
    }

    private Doctor requireApprovedDoctor(UUID doctorId) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
        if (doc.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ApiException(ErrorCode.DOCTOR_NOT_APPROVED);
        }
        return doc;
    }

    private void assertCanAccessAppointmentClinical(Appointment appt, AuthenticatedUser viewer) {
        if (viewer.getRole() == Role.ADMIN) {
            return;
        }
        if (viewer.getRole() == Role.PATIENT && appt.getPatientId().equals(viewer.getUserId())) {
            return;
        }
        if (viewer.getRole() == Role.DOCTOR && appt.getDoctorId().equals(viewer.getUserId())) {
            return;
        }
        throw new ApiException(ErrorCode.FORBIDDEN);
    }

    private ClinicalDtos.VisitNoteDto toVisitNoteDto(VisitNote n, Doctor doctor, User patient, Instant appointmentStartAt) {
        return new ClinicalDtos.VisitNoteDto(
                n.getId(),
                n.getAppointmentId(),
                n.getDoctorId(),
                doctor != null ? doctor.getUser().getFullName() : "",
                doctor != null ? doctor.getSpecialty().getNameEn() : "",
                doctor != null ? doctor.getSpecialty().getNameAr() : "",
                n.getPatientId(),
                patient != null ? patient.getFullName() : "",
                appointmentStartAt,
                n.getChiefComplaint(),
                n.getDiagnosis(),
                n.getExamination(),
                n.getAssessment(),
                n.getPlan(),
                n.getVitalsBp(),
                n.getVitalsHeartRate(),
                n.getVitalsTemperatureC(),
                n.getFollowUpDate(),
                n.getCreatedAt(),
                n.getUpdatedAt()
        );
    }

    private ClinicalDtos.PrescriptionDto toPrescriptionDto(Prescription rx, Doctor doctor, User patient) {
        List<ClinicalDtos.PrescriptionItemDto> itemDtos = rx.getItems().stream()
                .sorted(Comparator.comparingInt(PrescriptionItem::getPosition))
                .map(ClinicalDtos.PrescriptionItemDto::from)
                .toList();
        return new ClinicalDtos.PrescriptionDto(
                rx.getId(),
                rx.getAppointmentId(),
                rx.getDoctorId(),
                doctor != null ? doctor.getUser().getFullName() : "",
                doctor != null ? doctor.getSpecialty().getNameEn() : "",
                doctor != null ? doctor.getSpecialty().getNameAr() : "",
                rx.getPatientId(),
                patient != null ? patient.getFullName() : "",
                rx.getNotes(),
                rx.getStatus(),
                rx.getIssuedAt(),
                rx.getUpdatedAt(),
                itemDtos
        );
    }
}
