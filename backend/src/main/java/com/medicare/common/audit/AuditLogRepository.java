package com.medicare.common.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:action IS NULL OR a.action = :action)
              AND (:actorId IS NULL OR a.actorId = :actorId)
            ORDER BY a.createdAt DESC
            """)
    Page<AuditLog> search(@Param("action") AuditAction action,
                          @Param("actorId") UUID actorId,
                          Pageable pageable);
}
