package com.medicare.appointment;

import com.medicare.clinical.Prescription;
import com.medicare.clinical.PrescriptionRepository;
import com.medicare.clinical.VisitNote;
import com.medicare.clinical.VisitNoteRepository;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.web.PageResponse;
import com.medicare.config.MedicareProperties;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorAvailabilityService;
import com.medicare.doctor.DoctorRepository;
import com.medicare.notification.NotificationService;
import com.medicare.notification.NotificationType;
import com.medicare.review.Review;
import com.medicare.review.ReviewRepository;
import com.medicare.security.AuthenticatedUser;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import com.medicare.user.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentStatusHistoryRepository historyRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final DoctorAvailabilityService availabilityService;
    private final VisitNoteRepository visitNoteRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final MedicareProperties properties;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              AppointmentStatusHistoryRepository historyRepository,
                              DoctorRepository doctorRepository,
                              UserRepository userRepository,
                              DoctorAvailabilityService availabilityService,
                              VisitNoteRepository visitNoteRepository,
                              PrescriptionRepository prescriptionRepository,
                              ReviewRepository reviewRepository,
                              NotificationService notificationService,
                              AuditService auditService,
                              MedicareProperties properties,
                              Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.historyRepository = historyRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.visitNoteRepository = visitNoteRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.reviewRepository = reviewRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto bookAppointment(UUID patientId,
                                                                AppointmentDtos.BookAppointmentRequest req) {
        User patientUser = userRepository.findById(patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        Doctor doctor = doctorRepository.findByIdForUpdate(req.doctorId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doctor.getApprovalStatus() != ApprovalStatus.APPROVED
                || doctor.getUser().getStatus() != UserStatus.ACTIVE
                || !doctor.getSpecialty().isActive()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        Instant startAt = req.startAt();
        Instant endAt = startAt.plus(Duration.ofMinutes(doctor.getSlotDurationMinutes()));

        if (!availabilityService.isSlotBookableScheduleWise(doctor, startAt, endAt)) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE);
        }
        if (appointmentRepository.existsPatientOverlap(patientId, startAt, endAt, null)) {
            throw new ApiException(ErrorCode.PATIENT_TIME_CONFLICT);
        }
        if (appointmentRepository.existsDoctorOverlap(doctor.getUserId(), startAt, endAt, null)) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE);
        }

        Instant now = clock.instant();
        Appointment appointment = new Appointment(
                patientId,
                doctor.getUserId(),
                startAt,
                endAt,
                req.reason(),
                req.symptoms(),
                req.symptomsStartedOn(),
                req.notes(),
                now
        );
        appointment = appointmentRepository.saveAndFlush(appointment);

        historyRepository.save(new AppointmentStatusHistory(
                appointment.getId(),
                null,
                AppointmentStatus.PENDING.name(),
                patientId,
                req.reason(),
                null,
                startAt,
                now
        ));

        notificationService.notifyUser(
                doctor.getUserId(),
                NotificationType.APPOINTMENT_REQUESTED,
                appointment.getId(),
                Map.of(
                        "patientName", patientUser.getFullName(),
                        "startAt", startAt.toString(),
                        "timeZone", doctor.getTimeZone()
                )
        );
        auditService.record(patientId, Role.PATIENT.name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appointment.getId(), Map.of("toStatus", AppointmentStatus.PENDING.name()));

        return buildDetailDto(appointment, doctor, patientUser);
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentDtos.AppointmentSummaryDto> listMyAppointments(
            AuthenticatedUser viewer,
            String view,
            AppointmentStatus statusFilter,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String effectiveView = view != null ? view.trim().toLowerCase() : "all";

        List<Appointment> rawList;
        if (viewer.getRole() == Role.PATIENT) {
            rawList = switch (effectiveView) {
                case "upcoming" -> appointmentRepository.findAllByPatientIdAndStatusInOrderByStartAtAsc(
                        viewer.getUserId(), List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED));
                case "past" -> appointmentRepository.findAllByPatientIdAndStatusInOrderByStartAtDesc(
                        viewer.getUserId(), List.of(
                                AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED,
                                AppointmentStatus.REJECTED, AppointmentStatus.NO_SHOW));
                default -> appointmentRepository.findAllByPatientIdOrderByStartAtDesc(viewer.getUserId());
            };
        } else if (viewer.getRole() == Role.DOCTOR) {
            rawList = switch (effectiveView) {
                case "upcoming" -> appointmentRepository.findAllByDoctorIdAndStatusInOrderByStartAtAsc(
                        viewer.getUserId(), List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED));
                case "past" -> appointmentRepository.findAllByDoctorIdAndStatusInOrderByStartAtDesc(
                        viewer.getUserId(), List.of(
                                AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED,
                                AppointmentStatus.REJECTED, AppointmentStatus.NO_SHOW));
                default -> appointmentRepository.findAllByDoctorIdOrderByStartAtDesc(viewer.getUserId());
            };
        } else {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        List<Appointment> filtered = (statusFilter == null)
                ? rawList
                : rawList.stream().filter(a -> a.getStatus() == statusFilter).toList();

        int total = filtered.size();
        int fromIdx = Math.min(safePage * safeSize, total);
        int toIdx = Math.min(fromIdx + safeSize, total);
        List<Appointment> pageSlice = filtered.subList(fromIdx, toIdx);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);

        return new PageResponse<>(enrichSummaries(pageSlice), safePage, safeSize, total, totalPages);
    }

    @Transactional(readOnly = true)
    public AppointmentDtos.AppointmentDetailDto getAppointmentDetail(UUID appointmentId, AuthenticatedUser viewer) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        assertCanView(appt, viewer);
        Doctor doctor = doctorRepository.findWithUserAndSpecialtyById(appt.getDoctorId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        User patientUser = userRepository.findById(appt.getPatientId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return buildDetailDto(appt, doctor, patientUser);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto confirm(UUID appointmentId, UUID doctorId) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (appt.getStatus() != AppointmentStatus.PENDING) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        Instant now = clock.instant();
        appt.setStatus(AppointmentStatus.CONFIRMED);
        appt.touch(now);
        appt = appointmentRepository.save(appt);

        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), AppointmentStatus.PENDING.name(), AppointmentStatus.CONFIRMED.name(),
                doctorId, null, null, null, now
        ));
        notificationService.notifyUser(
                appt.getPatientId(),
                NotificationType.APPOINTMENT_CONFIRMED,
                appt.getId(),
                Map.of(
                        "doctorName", doctor.getUser().getFullName(),
                        "startAt", appt.getStartAt().toString(),
                        "timeZone", doctor.getTimeZone()
                )
        );
        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appt.getId(), Map.of("from", "PENDING", "to", "CONFIRMED"));

        User patientUser = userRepository.findById(appt.getPatientId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return buildDetailDto(appt, doctor, patientUser);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto reject(UUID appointmentId, UUID doctorId,
                                                       AppointmentDtos.RejectAppointmentRequest req) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (appt.getStatus() != AppointmentStatus.PENDING) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        Instant now = clock.instant();
        String reason = req.reason().trim();
        appt.setStatus(AppointmentStatus.REJECTED);
        appt.setRejectionReason(reason);
        appt.touch(now);
        appt = appointmentRepository.save(appt);

        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), AppointmentStatus.PENDING.name(), AppointmentStatus.REJECTED.name(),
                doctorId, reason, null, null, now
        ));
        notificationService.notifyUser(
                appt.getPatientId(),
                NotificationType.APPOINTMENT_REJECTED,
                appt.getId(),
                Map.of(
                        "doctorName", doctor.getUser().getFullName(),
                        "reason", reason
                )
        );
        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appt.getId(), Map.of("from", "PENDING", "to", "REJECTED"));

        User patientUser = userRepository.findById(appt.getPatientId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return buildDetailDto(appt, doctor, patientUser);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto cancel(UUID appointmentId, AuthenticatedUser actor, String rawReason) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Instant now = clock.instant();

        CancelledBy cancelledBy;
        if (actor.getRole() == Role.ADMIN) {
            cancelledBy = CancelledBy.ADMIN;
        } else if (actor.getRole() == Role.PATIENT && appt.getPatientId().equals(actor.getUserId())) {
            cancelledBy = CancelledBy.PATIENT;
            Instant cutoffLimit = appt.getStartAt().minus(properties.appointments().cancellationCutoff());
            if (!now.isBefore(cutoffLimit)) {
                throw new ApiException(ErrorCode.CANCELLATION_CUTOFF_PASSED);
            }
        } else if (actor.getRole() == Role.DOCTOR && appt.getDoctorId().equals(actor.getUserId())) {
            requireApprovedDoctor(actor.getUserId());
            cancelledBy = CancelledBy.DOCTOR;
        } else {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        if (!appt.getStatus().isActive()) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        AppointmentStatus prevStatus = appt.getStatus();
        String reason = (rawReason != null && !rawReason.isBlank()) ? rawReason.trim() : null;
        appt.setStatus(AppointmentStatus.CANCELLED);
        appt.setCancelledBy(cancelledBy);
        appt.setCancellationReason(reason);
        appt.touch(now);
        appt = appointmentRepository.save(appt);

        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), prevStatus.name(), AppointmentStatus.CANCELLED.name(),
                actor.getUserId(), reason, null, null, now
        ));

        Doctor doctor = doctorRepository.findWithUserAndSpecialtyById(appt.getDoctorId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        User patientUser = userRepository.findById(appt.getPatientId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        User actorUser = userRepository.findById(actor.getUserId()).orElse(null);
        String actorName = actorUser != null ? actorUser.getFullName() : actor.getRole().name();
        String safeReason = reason != null ? reason : "";

        Map<String, Object> notifParams = Map.of(
                "actorName", actorName,
                "startAt", appt.getStartAt().toString(),
                "timeZone", doctor.getTimeZone(),
                "reason", safeReason
        );

        if (cancelledBy == CancelledBy.PATIENT) {
            notificationService.notifyUser(doctor.getUserId(), NotificationType.APPOINTMENT_CANCELLED, appt.getId(), notifParams);
        } else if (cancelledBy == CancelledBy.DOCTOR) {
            notificationService.notifyUser(patientUser.getId(), NotificationType.APPOINTMENT_CANCELLED, appt.getId(), notifParams);
        } else {
            notificationService.notifyUser(patientUser.getId(), NotificationType.APPOINTMENT_CANCELLED, appt.getId(), notifParams);
            notificationService.notifyUser(doctor.getUserId(), NotificationType.APPOINTMENT_CANCELLED, appt.getId(), notifParams);
        }

        auditService.record(actor.getUserId(), actor.getRole().name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appt.getId(),
                Map.of("from", prevStatus.name(), "to", "CANCELLED", "cancelledBy", cancelledBy.name()));

        return buildDetailDto(appt, doctor, patientUser);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto reschedule(UUID appointmentId, UUID patientId,
                                                           AppointmentDtos.RescheduleAppointmentRequest req) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getPatientId().equals(patientId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (!appt.getStatus().isActive()) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        Instant now = clock.instant();
        Instant cutoffLimit = appt.getStartAt().minus(properties.appointments().cancellationCutoff());
        if (!now.isBefore(cutoffLimit)) {
            throw new ApiException(ErrorCode.CANCELLATION_CUTOFF_PASSED);
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(appt.getDoctorId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doctor.getApprovalStatus() != ApprovalStatus.APPROVED
                || doctor.getUser().getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE);
        }

        Instant newStartAt = req.newStartAt();
        Instant newEndAt = newStartAt.plus(Duration.ofMinutes(doctor.getSlotDurationMinutes()));

        if (!availabilityService.isSlotBookableScheduleWise(doctor, newStartAt, newEndAt)) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE);
        }
        if (appointmentRepository.existsPatientOverlap(patientId, newStartAt, newEndAt, appt.getId())) {
            throw new ApiException(ErrorCode.PATIENT_TIME_CONFLICT);
        }
        if (appointmentRepository.existsDoctorOverlap(doctor.getUserId(), newStartAt, newEndAt, appt.getId())) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE);
        }

        Instant oldStartAt = appt.getStartAt();
        AppointmentStatus prevStatus = appt.getStatus();
        appt.setStartAt(newStartAt);
        appt.setEndAt(newEndAt);
        appt.setStatus(AppointmentStatus.PENDING);
        appt.setReminderSentAt(null);
        appt.touch(now);
        appt = appointmentRepository.saveAndFlush(appt);

        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), prevStatus.name(), AppointmentStatus.PENDING.name(),
                patientId, req.reason(), oldStartAt, newStartAt, now
        ));

        User patientUser = userRepository.findById(patientId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        notificationService.notifyUser(
                doctor.getUserId(),
                NotificationType.APPOINTMENT_RESCHEDULED,
                appt.getId(),
                Map.of(
                        "patientName", patientUser.getFullName(),
                        "startAt", newStartAt.toString(),
                        "timeZone", doctor.getTimeZone()
                )
        );
        auditService.record(patientId, Role.PATIENT.name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appt.getId(),
                Map.of("rescheduled", true, "oldStartAt", oldStartAt.toString(), "newStartAt", newStartAt.toString()));

        return buildDetailDto(appt, doctor, patientUser);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto complete(UUID appointmentId, UUID doctorId) {
        return finishAppointment(appointmentId, doctorId, AppointmentStatus.COMPLETED);
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto markNoShow(UUID appointmentId, UUID doctorId) {
        return finishAppointment(appointmentId, doctorId, AppointmentStatus.NO_SHOW);
    }

    private AppointmentDtos.AppointmentDetailDto finishAppointment(UUID appointmentId, UUID doctorId,
                                                                   AppointmentStatus targetStatus) {
        Doctor doctor = requireApprovedDoctor(doctorId);
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getDoctorId().equals(doctorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (appt.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
        Instant now = clock.instant();
        if (now.isBefore(appt.getStartAt())) {
            throw new ApiException(ErrorCode.APPOINTMENT_NOT_STARTED);
        }

        appt.setStatus(targetStatus);
        appt.touch(now);
        appt = appointmentRepository.save(appt);

        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), AppointmentStatus.CONFIRMED.name(), targetStatus.name(),
                doctorId, null, null, null, now
        ));
        auditService.record(doctorId, Role.DOCTOR.name(), AuditAction.APPOINTMENT_STATUS_CHANGED,
                "appointment", appt.getId(), Map.of("from", "CONFIRMED", "to", targetStatus.name()));

        User patientUser = userRepository.findById(appt.getPatientId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return buildDetailDto(appt, doctor, patientUser);
    }

    public List<AppointmentDtos.AppointmentSummaryDto> enrichSummaries(List<Appointment> appointments) {
        if (appointments.isEmpty()) {
            return List.of();
        }
        Set<UUID> doctorIds = new HashSet<>();
        Set<UUID> patientIds = new HashSet<>();
        List<UUID> appointmentIds = new ArrayList<>(appointments.size());
        for (Appointment a : appointments) {
            doctorIds.add(a.getDoctorId());
            patientIds.add(a.getPatientId());
            appointmentIds.add(a.getId());
        }

        Map<UUID, Doctor> doctorsById = new HashMap<>();
        for (UUID docId : doctorIds) {
            doctorRepository.findWithUserAndSpecialtyById(docId).ifPresent(d -> doctorsById.put(docId, d));
        }
        Map<UUID, User> patientsById = new HashMap<>();
        userRepository.findAllById(patientIds).forEach(u -> patientsById.put(u.getId(), u));

        Set<UUID> noteApptIds = new HashSet<>();
        visitNoteRepository.findAllByAppointmentIdIn(appointmentIds).forEach(n -> noteApptIds.add(n.getAppointmentId()));

        Set<UUID> reviewApptIds = new HashSet<>();
        reviewRepository.findAllByAppointmentIdIn(appointmentIds).forEach(r -> reviewApptIds.add(r.getAppointmentId()));

        return appointments.stream().map(a -> {
            Doctor doc = doctorsById.get(a.getDoctorId());
            User pat = patientsById.get(a.getPatientId());
            return new AppointmentDtos.AppointmentSummaryDto(
                    a.getId(),
                    a.getPatientId(),
                    pat != null ? pat.getFullName() : "",
                    a.getDoctorId(),
                    doc != null ? doc.getUser().getFullName() : "",
                    doc != null ? doc.getSpecialty().getNameEn() : "",
                    doc != null ? doc.getSpecialty().getNameAr() : "",
                    doc != null ? doc.getClinicName() : null,
                    doc != null ? doc.getTimeZone() : "Africa/Cairo",
                    doc != null ? doc.getConsultationFee() : null,
                    a.getStartAt(),
                    a.getEndAt(),
                    a.getStatus(),
                    a.getReason(),
                    noteApptIds.contains(a.getId()),
                    reviewApptIds.contains(a.getId()),
                    a.getCreatedAt()
            );
        }).toList();
    }

    private AppointmentDtos.AppointmentDetailDto buildDetailDto(Appointment appt, Doctor doctor, User patientUser) {
        List<AppointmentDtos.StatusHistoryDto> history = historyRepository
                .findAllByAppointmentIdOrderByChangedAtAsc(appt.getId()).stream()
                .map(AppointmentDtos.StatusHistoryDto::from)
                .toList();

        AppointmentDtos.VisitNoteSummaryDto noteDto = visitNoteRepository.findByAppointmentId(appt.getId())
                .map(n -> new AppointmentDtos.VisitNoteSummaryDto(
                        n.getId(), n.getChiefComplaint(), n.getDiagnosis(), n.getExamination(),
                        n.getAssessment(), n.getPlan(), n.getVitalsBp(), n.getVitalsHeartRate(),
                        n.getVitalsTemperatureC(), n.getFollowUpDate(), n.getCreatedAt(), n.getUpdatedAt()
                ))
                .orElse(null);

        List<AppointmentDtos.PrescriptionSummaryDto> rxDtos = prescriptionRepository
                .findAllByAppointmentIdOrderByIssuedAtDesc(appt.getId()).stream()
                .map(rx -> new AppointmentDtos.PrescriptionSummaryDto(
                        rx.getId(),
                        rx.getStatus().name(),
                        rx.getNotes(),
                        rx.getIssuedAt(),
                        rx.getItems().stream()
                                .sorted(Comparator.comparingInt(i -> i.getPosition()))
                                .map(i -> new AppointmentDtos.PrescriptionItemSummaryDto(
                                        i.getId(), i.getMedicationName(), i.getDosage(), i.getFrequency(),
                                        i.getRoute(), i.getDurationDays(), i.getInstructions()))
                                .toList()
                ))
                .toList();

        AppointmentDtos.ReviewSummaryDto reviewDto = reviewRepository.findByAppointmentId(appt.getId())
                .map(r -> new AppointmentDtos.ReviewSummaryDto(r.getId(), r.getRating(), r.getComment(), r.getCreatedAt()))
                .orElse(null);

        return new AppointmentDtos.AppointmentDetailDto(
                appt.getId(),
                appt.getPatientId(),
                patientUser.getFullName(),
                patientUser.getEmail(),
                patientUser.getPhone(),
                appt.getDoctorId(),
                doctor.getUser().getFullName(),
                doctor.getSpecialty().getNameEn(),
                doctor.getSpecialty().getNameAr(),
                doctor.getClinicName(),
                doctor.getClinicAddress(),
                doctor.getTimeZone(),
                doctor.getConsultationFee(),
                appt.getStartAt(),
                appt.getEndAt(),
                appt.getStatus(),
                appt.getReason(),
                appt.getSymptoms(),
                appt.getSymptomsStartedOn(),
                appt.getNotes(),
                appt.getRejectionReason(),
                appt.getCancellationReason(),
                appt.getCancelledBy(),
                appt.getCreatedAt(),
                appt.getUpdatedAt(),
                history,
                noteDto,
                rxDtos,
                reviewDto
        );
    }

    private Doctor requireApprovedDoctor(UUID doctorId) {
        Doctor doctor = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
        if (doctor.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ApiException(ErrorCode.DOCTOR_NOT_APPROVED);
        }
        return doctor;
    }

    private void assertCanView(Appointment appt, AuthenticatedUser viewer) {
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
}
