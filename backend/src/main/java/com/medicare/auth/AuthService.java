package com.medicare.auth;

import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.config.MedicareProperties;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.patient.Patient;
import com.medicare.patient.PatientRepository;
import com.medicare.security.JwtService;
import com.medicare.security.PasswordPolicy;
import com.medicare.specialty.Specialty;
import com.medicare.specialty.SpecialtyRepository;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserProfileService;
import com.medicare.user.UserRepository;
import com.medicare.user.UserStatus;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserProfileService userProfileService;
    private final AuthSecurityStateService securityStateService;
    private final PasswordResetMailDispatcher mailDispatcher;
    private final AuditService auditService;
    private final MedicareProperties properties;
    private final MessageSource messageSource;
    private final Clock clock;

    public AuthService(UserRepository userRepository,
                       PatientRepository patientRepository,
                       DoctorRepository doctorRepository,
                       SpecialtyRepository specialtyRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       UserProfileService userProfileService,
                       AuthSecurityStateService securityStateService,
                       PasswordResetMailDispatcher mailDispatcher,
                       AuditService auditService,
                       MedicareProperties properties,
                       MessageSource messageSource,
                       Clock clock) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userProfileService = userProfileService;
        this.securityStateService = securityStateService;
        this.mailDispatcher = mailDispatcher;
        this.auditService = auditService;
        this.properties = properties;
        this.messageSource = messageSource;
        this.clock = clock;
    }

    @Transactional
    public AuthDtos.AuthResponse registerPatient(AuthDtos.RegisterPatientRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(ErrorCode.EMAIL_EXISTS);
        }
        PasswordPolicy.validateOrThrow(request.password());

        Instant now = clock.instant();
        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                Role.PATIENT,
                request.fullName(),
                request.phone(),
                request.preferredLanguage(),
                now
        );
        user = userRepository.save(user);

        Patient patient = Patient.createForUser(user, now);
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setBloodType(request.bloodType());
        patientRepository.save(patient);

        auditService.record(user.getId(), Role.PATIENT.name(), AuditAction.USER_REGISTERED,
                "user", user.getId(), Map.of("role", Role.PATIENT.name()));
        return issueTokenPair(user, UUID.randomUUID(), now);
    }

    @Transactional
    public AuthDtos.AuthResponse registerDoctor(AuthDtos.RegisterDoctorRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(ErrorCode.EMAIL_EXISTS);
        }
        String license = request.licenseNumber().trim();
        if (doctorRepository.existsByLicenseNumberIgnoreCase(license)) {
            throw new ApiException(ErrorCode.LICENSE_EXISTS);
        }
        PasswordPolicy.validateOrThrow(request.password());

        Specialty specialty = specialtyRepository.findById(request.specialtyId())
                .filter(Specialty::isActive)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        String zone = resolveValidZoneOrThrow(request.timeZone());

        Instant now = clock.instant();
        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                Role.DOCTOR,
                request.fullName(),
                request.phone(),
                request.preferredLanguage(),
                now
        );
        user = userRepository.save(user);

        Doctor doctor = Doctor.createForUser(
                user,
                specialty,
                license,
                request.bio(),
                request.yearsOfExperience(),
                request.consultationFee(),
                request.clinicName(),
                request.clinicAddress(),
                zone,
                now
        );
        doctorRepository.save(doctor);

        auditService.record(user.getId(), Role.DOCTOR.name(), AuditAction.USER_REGISTERED,
                "doctor", user.getId(), Map.of("role", Role.DOCTOR.name(), "specialtyId", specialty.getId().toString()));
        return issueTokenPair(user, UUID.randomUUID(), now);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        Instant now = clock.instant();
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new ApiException(ErrorCode.ACCOUNT_LOCKED);
        }
        if (user.getLockedUntil() != null && !user.getLockedUntil().isAfter(now)) {
            user.setLockedUntil(null);
            user.setFailedLoginAttempts(0);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            boolean lockedNow = securityStateService.recordFailedLogin(user.getId(), now);
            throw new ApiException(lockedNow ? ErrorCode.ACCOUNT_LOCKED : ErrorCode.INVALID_CREDENTIALS);
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        user.touch(now);
        userRepository.save(user);

        return issueTokenPair(user, UUID.randomUUID(), now);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        Instant now = clock.instant();
        String tokenHash = TokenUtil.sha256Hex(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (existing.getRevokedAt() != null) {
            securityStateService.revokeFamilyOnReuse(existing.getUserId(), existing.getFamilyId(), now);
            throw new ApiException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (!existing.getExpiresAt().isAfter(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new ApiException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REFRESH_TOKEN));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }

        String rawNextRefresh = TokenUtil.generateRefreshToken();
        String nextHash = TokenUtil.sha256Hex(rawNextRefresh);
        Duration refreshTtl = properties.jwt().refreshTtl();
        RefreshToken nextToken = new RefreshToken(
                user.getId(),
                nextHash,
                existing.getFamilyId(),
                now.plus(refreshTtl),
                now
        );
        nextToken = refreshTokenRepository.save(nextToken);

        existing.setRevokedAt(now);
        existing.setReplacedBy(nextToken.getId());
        refreshTokenRepository.save(existing);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getRole());
        return new AuthDtos.AuthResponse(
                accessToken,
                rawNextRefresh,
                jwtService.getAccessTtlSeconds(),
                userProfileService.toDto(user)
        );
    }

    @Transactional
    public void logout(AuthDtos.LogoutRequest request) {
        Instant now = clock.instant();
        String hash = TokenUtil.sha256Hex(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token ->
                refreshTokenRepository.revokeFamily(token.getFamilyId(), now));
    }

    @Transactional
    public AuthDtos.ForgotPasswordResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        Instant now = clock.instant();
        String email = request.email().trim().toLowerCase();
        Optional<User> optUser = userRepository.findByEmailIgnoreCase(email);

        if (optUser.isPresent()) {
            User user = optUser.get();
            if (user.getStatus() == UserStatus.ACTIVE) {
                MedicareProperties.PasswordReset resetProps = properties.passwordReset();
                Duration rateWindow = resetProps != null && resetProps.rateWindow() != null
                        ? resetProps.rateWindow() : Duration.ofMinutes(15);
                int maxPerWindow = resetProps != null && resetProps.maxRequestsPerWindow() > 0
                        ? resetProps.maxRequestsPerWindow() : 3;
                Duration ttl = resetProps != null && resetProps.ttl() != null
                        ? resetProps.ttl() : Duration.ofMinutes(30);

                long recentCount = passwordResetTokenRepository.countByUserIdAndCreatedAtAfter(
                        user.getId(), now.minus(rateWindow));
                if (recentCount < maxPerWindow) {
                    passwordResetTokenRepository.invalidateAllUnusedForUser(user.getId(), now);
                    String formattedCode = TokenUtil.generateFormattedResetCode();
                    String normalizedHash = TokenUtil.sha256Hex(TokenUtil.normalizeResetCode(formattedCode));
                    Instant expiresAt = now.plus(ttl);
                    PasswordResetToken resetToken = new PasswordResetToken(
                            user.getId(),
                            normalizedHash,
                            expiresAt,
                            resolveClientIp(),
                            now
                    );
                    passwordResetTokenRepository.save(resetToken);
                    auditService.record(user.getId(), user.getRole().name(), AuditAction.PASSWORD_RESET_REQUESTED,
                            "user", user.getId(), Map.of());
                    mailDispatcher.dispatchResetCode(user, formattedCode, expiresAt);
                }
            }
        }

        String msg = messageSource.getMessage(
                "auth.forgot_password.accepted",
                null,
                "If an active account matches that email, password reset instructions have been sent.",
                LocaleContextHolder.getLocale()
        );
        return new AuthDtos.ForgotPasswordResponse(msg);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        Instant now = clock.instant();
        String normalized = TokenUtil.normalizeResetCode(request.code());
        if (normalized.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_RESET_TOKEN);
        }
        String hash = TokenUtil.sha256Hex(normalized);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_RESET_TOKEN));

        if (resetToken.getUsedAt() != null || !resetToken.getExpiresAt().isAfter(now)) {
            throw new ApiException(ErrorCode.INVALID_RESET_TOKEN);
        }

        PasswordPolicy.validateOrThrow(request.newPassword());

        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_RESET_TOKEN));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED);
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.touch(now);
        userRepository.save(user);

        resetToken.setUsedAt(now);
        passwordResetTokenRepository.save(resetToken);
        passwordResetTokenRepository.invalidateAllUnusedForUser(user.getId(), now);
        refreshTokenRepository.revokeAllForUser(user.getId(), now);

        auditService.record(user.getId(), user.getRole().name(), AuditAction.PASSWORD_RESET_COMPLETED,
                "user", user.getId(), Map.of());
    }

    private AuthDtos.AuthResponse issueTokenPair(User user, UUID familyId, Instant now) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getRole());
        String rawRefreshToken = TokenUtil.generateRefreshToken();
        String hash = TokenUtil.sha256Hex(rawRefreshToken);
        RefreshToken refreshToken = new RefreshToken(
                user.getId(),
                hash,
                familyId,
                now.plus(properties.jwt().refreshTtl()),
                now
        );
        refreshTokenRepository.save(refreshToken);
        return new AuthDtos.AuthResponse(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessTtlSeconds(),
                userProfileService.toDto(user)
        );
    }

    private String resolveValidZoneOrThrow(String requestedZone) {
        String zone = (requestedZone != null && !requestedZone.isBlank())
                ? requestedZone.trim()
                : properties.clinic().defaultZone();
        try {
            return ZoneId.of(zone).getId();
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("timeZone", "Invalid IANA time zone")));
        }
    }

    private String resolveClientIp() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            HttpServletRequest req = sra.getRequest();
            String forwarded = req.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return req.getRemoteAddr();
        }
        return null;
    }
}
