package com.medicare.common.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, Clock clock, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(UUID actorId, String actorRole, AuditAction action,
                       String entityType, UUID entityId, Map<String, ?> details) {
        String serialized = null;
        if (details != null && !details.isEmpty()) {
            try {
                serialized = objectMapper.writeValueAsString(details);
            } catch (Exception ignored) {
                serialized = "{}";
            }
        }
        AuditLog entry = new AuditLog(
                actorId,
                actorRole,
                action,
                entityType,
                entityId,
                serialized,
                resolveClientIp(),
                clock.instant()
        );
        auditLogRepository.save(entry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependent(UUID actorId, String actorRole, AuditAction action,
                                  String entityType, UUID entityId, Map<String, ?> details) {
        record(actorId, actorRole, action, entityType, entityId, details);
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
