package com.medicare.auth;

import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthSecurityStateService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditService auditService;

    public AuthSecurityStateService(UserRepository userRepository,
                                    RefreshTokenRepository refreshTokenRepository,
                                    AuditService auditService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditService = auditService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean recordFailedLogin(UUID userId, Instant now) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }
        int nextAttempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(nextAttempts);
        boolean lockedNow = false;
        if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(now.plus(LOCKOUT_DURATION));
            lockedNow = true;
        }
        user.touch(now);
        userRepository.save(user);

        auditService.record(user.getId(), user.getRole().name(), AuditAction.LOGIN_FAILED,
                "user", user.getId(), Map.of("attempts", nextAttempts));
        if (lockedNow) {
            auditService.record(user.getId(), user.getRole().name(), AuditAction.ACCOUNT_LOCKED,
                    "user", user.getId(), Map.of("lockedUntil", user.getLockedUntil().toString()));
        }
        return lockedNow;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamilyOnReuse(UUID userId, UUID familyId, Instant now) {
        refreshTokenRepository.revokeFamily(familyId, now);
        auditService.record(userId, null, AuditAction.REFRESH_TOKEN_REUSE_DETECTED,
                "refresh_token_family", familyId, Map.of());
    }
}
