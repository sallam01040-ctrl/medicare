package com.medicare.admin;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentDtos;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentService;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.auth.RefreshTokenRepository;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditLog;
import com.medicare.common.audit.AuditLogRepository;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.web.PageResponse;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.doctor.DoctorService;
import com.medicare.notification.NotificationService;
import com.medicare.notification.NotificationType;
import com.medicare.security.AuthenticatedUser;
import com.medicare.security.PasswordPolicy;
import com.medicare.specialty.Specialty;
import com.medicare.specialty.SpecialtyRepository;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserDto;
import com.medicare.user.UserProfileService;
import com.medicare.user.UserRepository;
import com.medicare.user.UserStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final SpecialtyRepository specialtyRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileService userProfileService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;

    public AdminService(UserRepository userRepository,
                        DoctorRepository doctorRepository,
                        AppointmentRepository appointmentRepository,
                        RefreshTokenRepository refreshTokenRepository,
                        AuditLogRepository auditLogRepository,
                        SpecialtyRepository specialtyRepository,
                        PasswordEncoder passwordEncoder,
                        UserProfileService userProfileService,
                        DoctorService doctorService,
                        AppointmentService appointmentService,
                        NotificationService notificationService,
                        AuditService auditService,
                        Clock clock) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditLogRepository = auditLogRepository;
        this.specialtyRepository = specialtyRepository;
        this.passwordEncoder = passwordEncoder;
        this.userProfileService = userProfileService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminDtos.DashboardResponse getDashboard() {
        long totalPatients = userRepository.countByRole(Role.PATIENT);
        long totalDoctors = doctorRepository.count();
        long approvedDoctors = doctorRepository.countByApprovalStatus(ApprovalStatus.APPROVED);
        long pendingDoctors = doctorRepository.countByApprovalStatus(ApprovalStatus.PENDING);
        long rejectedDoctors = doctorRepository.countByApprovalStatus(ApprovalStatus.REJECTED);
        long totalUsers = userRepository.count();
        long totalAppointments = appointmentRepository.count();
        long activeSpecialties = specialtyRepository.findAllByActiveTrueOrderByNameEnAsc().size();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AppointmentStatus st : AppointmentStatus.values()) {
            byStatus.put(st.name(), appointmentRepository.countByStatus(st));
        }

        Instant now = clock.instant();
        Instant sixMonthsAgo = LocalDate.ofInstant(now, ZoneOffset.UTC)
                .withDayOfMonth(1)
                .minusMonths(5)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Map<String, long[]> growthByMonth = new TreeMap<>();
        for (Object[] row : userRepository.countMonthlyUserGrowth(sixMonthsAgo)) {
            String month = row[0].toString();
            String roleStr = row[1].toString();
            long count = ((Number) row[2]).longValue();
            long[] counts = growthByMonth.computeIfAbsent(month, k -> new long[3]);
            if (Role.PATIENT.name().equals(roleStr)) counts[0] += count;
            else if (Role.DOCTOR.name().equals(roleStr)) counts[1] += count;
            else if (Role.ADMIN.name().equals(roleStr)) counts[2] += count;
        }
        List<AdminDtos.MonthlyGrowthPoint> growth = new ArrayList<>();
        growthByMonth.forEach((m, c) -> growth.add(new AdminDtos.MonthlyGrowthPoint(m, c[0], c[1], c[2])));

        Instant fourteenDaysAgo = now.minus(14, ChronoUnit.DAYS);
        Instant fourteenDaysAhead = now.plus(14, ChronoUnit.DAYS);
        List<AdminDtos.DailyActivityPoint> dailyActivity = appointmentRepository
                .countDailyActivity(fourteenDaysAgo, fourteenDaysAhead)
                .stream()
                .map(row -> new AdminDtos.DailyActivityPoint(row[0].toString(), ((Number) row[1]).longValue()))
                .toList();

        return new AdminDtos.DashboardResponse(
                totalUsers,
                totalPatients,
                totalDoctors,
                approvedDoctors,
                pendingDoctors,
                rejectedDoctors,
                totalAppointments,
                activeSpecialties,
                byStatus,
                growth,
                dailyActivity
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<UserDto> listUsers(String query, Role role, UserStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String q = query != null ? query.trim() : "";
        Page<User> users = userRepository.searchUsers(q, role, status, PageRequest.of(safePage, safeSize));
        return PageResponse.from(users.map(userProfileService::toDto));
    }

    @Transactional
    public UserDto createAdmin(UUID actorId, AdminDtos.CreateAdminRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(ErrorCode.EMAIL_EXISTS);
        }
        PasswordPolicy.validateOrThrow(req.password());
        Instant now = clock.instant();
        User admin = new User(
                email,
                passwordEncoder.encode(req.password()),
                Role.ADMIN,
                req.fullName(),
                req.phone(),
                req.preferredLanguage(),
                now
        );
        admin = userRepository.save(admin);
        auditService.record(actorId, Role.ADMIN.name(), AuditAction.ADMIN_CREATED,
                "user", admin.getId(), Map.of("email", email));
        return userProfileService.toDto(admin);
    }

    @Transactional
    public UserDto activateUser(UUID actorId, UUID targetUserId) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Instant now = clock.instant();
        target.setStatus(UserStatus.ACTIVE);
        target.setFailedLoginAttempts(0);
        target.setLockedUntil(null);
        target.touch(now);
        target = userRepository.save(target);
        auditService.record(actorId, Role.ADMIN.name(), AuditAction.USER_ACTIVATED,
                "user", targetUserId, Map.of());
        return userProfileService.toDto(target);
    }

    @Transactional
    public UserDto deactivateUser(UUID actorId, UUID targetUserId) {
        if (actorId.equals(targetUserId)) {
            throw new ApiException(ErrorCode.CANNOT_DEACTIVATE_SELF);
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (target.getRole() == Role.ADMIN && target.getStatus() == UserStatus.ACTIVE) {
            long activeAdmins = userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE);
            if (activeAdmins <= 1) {
                throw new ApiException(ErrorCode.CANNOT_DEACTIVATE_LAST_ADMIN);
            }
        }
        Instant now = clock.instant();
        target.setStatus(UserStatus.INACTIVE);
        target.touch(now);
        target = userRepository.save(target);
        refreshTokenRepository.revokeAllForUser(targetUserId, now);
        auditService.record(actorId, Role.ADMIN.name(), AuditAction.USER_DEACTIVATED,
                "user", targetUserId, Map.of());
        return userProfileService.toDto(target);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminDtos.AdminDoctorDto> listDoctors(ApprovalStatus approvalStatus, String query, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String q = query != null ? query.trim() : "";
        Page<Doctor> doctorPage = doctorRepository.adminSearchDoctors(approvalStatus, q, PageRequest.of(safePage, safeSize));
        Map<UUID, DoctorService.RatingSummary> ratings = doctorService.fetchRatingSummaries(
                doctorPage.getContent().stream().map(Doctor::getUserId).toList());
        return PageResponse.from(doctorPage.map(d -> toAdminDoctorDto(
                d, ratings.getOrDefault(d.getUserId(), DoctorService.RatingSummary.EMPTY))));
    }

    @Transactional
    public AdminDtos.AdminDoctorDto approveDoctor(UUID adminId, UUID doctorId) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Instant now = clock.instant();
        doc.setApprovalStatus(ApprovalStatus.APPROVED);
        doc.setRejectionReason(null);
        doc.setApprovedAt(now);
        doc.setApprovedBy(adminId);
        doc.touch(now);
        doc = doctorRepository.save(doc);

        notificationService.notifyUser(doctorId, NotificationType.DOCTOR_APPROVED, null, Map.of());
        auditService.record(adminId, Role.ADMIN.name(), AuditAction.DOCTOR_APPROVED,
                "doctor", doctorId, Map.of());
        return toAdminDoctorDto(doc, doctorService.fetchSingleRatingSummary(doctorId));
    }

    @Transactional
    public AdminDtos.AdminDoctorDto rejectDoctor(UUID adminId, UUID doctorId, AdminDtos.RejectDoctorRequest req) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Instant now = clock.instant();
        String reason = req.reason().trim();
        doc.setApprovalStatus(ApprovalStatus.REJECTED);
        doc.setRejectionReason(reason);
        doc.touch(now);
        doc = doctorRepository.save(doc);

        notificationService.notifyUser(doctorId, NotificationType.DOCTOR_REJECTED, null, Map.of("reason", reason));
        auditService.record(adminId, Role.ADMIN.name(), AuditAction.DOCTOR_REJECTED,
                "doctor", doctorId, Map.of("reason", reason));
        return toAdminDoctorDto(doc, doctorService.fetchSingleRatingSummary(doctorId));
    }

    @Transactional
    public AdminDtos.AdminDoctorDto updateDoctor(UUID adminId, UUID doctorId, AdminDtos.AdminUpdateDoctorRequest req) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        String license = req.licenseNumber().trim();
        if (doctorRepository.existsByLicenseNumberIgnoreCaseAndUserIdNot(license, doctorId)) {
            throw new ApiException(ErrorCode.LICENSE_EXISTS);
        }
        Specialty specialty = specialtyRepository.findById(req.specialtyId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        String validZone;
        try {
            validZone = java.time.ZoneId.of(req.timeZone().trim()).getId();
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("timeZone", "Invalid IANA time zone")));
        }

        doc.setSpecialty(specialty);
        doc.setLicenseNumber(license);
        doc.setBio(req.bio());
        doc.setYearsOfExperience(req.yearsOfExperience());
        doc.setConsultationFee(req.consultationFee());
        doc.setClinicName(req.clinicName());
        doc.setClinicAddress(req.clinicAddress());
        doc.setTimeZone(validZone);
        doc.setSlotDurationMinutes(req.slotDurationMinutes());
        doc.touch(clock.instant());
        doc = doctorRepository.save(doc);

        auditService.record(adminId, Role.ADMIN.name(), AuditAction.DOCTOR_UPDATED,
                "doctor", doctorId, Map.of("specialtyId", specialty.getId().toString()));
        return toAdminDoctorDto(doc, doctorService.fetchSingleRatingSummary(doctorId));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentDtos.AppointmentSummaryDto> listAppointments(
            AppointmentStatus status,
            UUID doctorId,
            UUID patientId,
            Instant fromAt,
            Instant toAt,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Specification<Appointment> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (doctorId != null) {
                predicates.add(cb.equal(root.get("doctorId"), doctorId));
            }
            if (patientId != null) {
                predicates.add(cb.equal(root.get("patientId"), patientId));
            }
            if (fromAt != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), fromAt));
            }
            if (toAt != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startAt"), toAt));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Appointment> appts = appointmentRepository.findAll(
                spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "startAt")));
        List<AppointmentDtos.AppointmentSummaryDto> enriched = appointmentService.enrichSummaries(appts.getContent());
        return new PageResponse<>(
                enriched,
                appts.getNumber(),
                appts.getSize(),
                appts.getTotalElements(),
                appts.getTotalPages()
        );
    }

    @Transactional
    public AppointmentDtos.AppointmentDetailDto cancelAppointment(UUID appointmentId, AuthenticatedUser admin, String reason) {
        return appointmentService.cancel(appointmentId, admin, reason);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminDtos.AuditLogDto> listAuditLogs(AuditAction action, UUID actorId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AuditLog> logs = auditLogRepository.search(action, actorId, PageRequest.of(safePage, safeSize));
        return PageResponse.from(logs.map(a -> new AdminDtos.AuditLogDto(
                a.getId(), a.getActorId(), a.getActorRole(), a.getAction(),
                a.getEntityType(), a.getEntityId(), a.getDetails(), a.getIpAddress(), a.getCreatedAt()
        )));
    }

    private AdminDtos.AdminDoctorDto toAdminDoctorDto(Doctor d, DoctorService.RatingSummary rs) {
        User u = d.getUser();
        Specialty s = d.getSpecialty();
        return new AdminDtos.AdminDoctorDto(
                d.getUserId(),
                u.getEmail(),
                u.getFullName(),
                u.getPhone(),
                u.getStatus(),
                s.getId(),
                s.getNameEn(),
                s.getNameAr(),
                d.getLicenseNumber(),
                d.getBio(),
                d.getYearsOfExperience(),
                d.getConsultationFee(),
                d.getClinicName(),
                d.getClinicAddress(),
                d.getApprovalStatus(),
                d.getRejectionReason(),
                d.getApprovedAt(),
                d.getTimeZone(),
                d.getSlotDurationMinutes(),
                u.getPhotoPath() != null,
                rs.average(),
                rs.count(),
                d.getCreatedAt()
        );
    }
}
