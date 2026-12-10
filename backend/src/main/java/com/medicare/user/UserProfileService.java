package com.medicare.user;

import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.auth.RefreshTokenRepository;
import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.storage.PhotoStorageService;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.security.AuthenticatedUser;
import com.medicare.security.PasswordPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UserProfileService {

    private static final List<AppointmentStatus> RELATIONSHIP_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.COMPLETED
    );

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhotoStorageService photoStorageService;
    private final AuditService auditService;
    private final Clock clock;

    public UserProfileService(UserRepository userRepository,
                              DoctorRepository doctorRepository,
                              AppointmentRepository appointmentRepository,
                              RefreshTokenRepository refreshTokenRepository,
                              PasswordEncoder passwordEncoder,
                              PhotoStorageService photoStorageService,
                              AuditService auditService,
                              Clock clock) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.photoStorageService = photoStorageService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserDto getMe(UUID userId) {
        User user = findUserOrThrow(userId);
        return toDto(user);
    }

    @Transactional
    public UserDto updateMe(UUID userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        user.setFullName(request.fullName());
        user.setPhone(request.phone());
        if (request.preferredLanguage() != null) {
            user.setPreferredLanguage(request.preferredLanguage());
        }
        user.touch(clock.instant());
        userRepository.save(user);
        return toDto(user);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findUserOrThrow(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.WRONG_CURRENT_PASSWORD);
        }
        PasswordPolicy.validateOrThrow(request.newPassword());
        Instant now = clock.instant();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.touch(now);
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, now);
        auditService.record(userId, user.getRole().name(), AuditAction.PASSWORD_CHANGED, "user", userId, Map.of());
    }

    @Transactional
    public UserDto uploadPhoto(UUID userId, MultipartFile file) {
        User user = findUserOrThrow(userId);
        String oldPath = user.getPhotoPath();
        String newPath = photoStorageService.store(file);
        user.setPhotoPath(newPath);
        user.touch(clock.instant());
        userRepository.save(user);
        if (oldPath != null) {
            photoStorageService.deleteQuietly(oldPath);
        }
        return toDto(user);
    }

    @Transactional
    public UserDto deletePhoto(UUID userId) {
        User user = findUserOrThrow(userId);
        String oldPath = user.getPhotoPath();
        user.setPhotoPath(null);
        user.touch(clock.instant());
        userRepository.save(user);
        if (oldPath != null) {
            photoStorageService.deleteQuietly(oldPath);
        }
        return toDto(user);
    }

    @Transactional(readOnly = true)
    public PhotoStorageService.StoredPhoto loadUserPhoto(UUID targetUserId, AuthenticatedUser viewer) {
        User target = findUserOrThrow(targetUserId);
        boolean allowed = viewer.getUserId().equals(targetUserId)
                || viewer.getRole() == Role.ADMIN
                || target.getRole() == Role.DOCTOR
                || (viewer.getRole() == Role.DOCTOR && target.getRole() == Role.PATIENT
                    && appointmentRepository.existsByDoctorIdAndPatientIdAndStatusIn(
                            viewer.getUserId(), targetUserId, RELATIONSHIP_STATUSES));
        if (!allowed || target.getPhotoPath() == null) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        return photoStorageService.load(target.getPhotoPath());
    }

    public UserDto toDto(User user) {
        ApprovalStatus approvalStatus = null;
        String rejectionReason = null;
        if (user.getRole() == Role.DOCTOR) {
            Doctor doc = doctorRepository.findById(user.getId()).orElse(null);
            if (doc != null) {
                approvalStatus = doc.getApprovalStatus();
                rejectionReason = doc.getRejectionReason();
            }
        }
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getFullName(),
                user.getPhone(),
                user.getPreferredLanguage(),
                user.getPhotoPath() != null,
                approvalStatus,
                rejectionReason,
                user.getCreatedAt()
        );
    }

    private User findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
