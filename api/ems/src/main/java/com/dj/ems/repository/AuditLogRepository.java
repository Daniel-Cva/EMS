package com.dj.ems.repository;

import com.dj.ems.entity.AuditLog;

import com.dj.ems.dto.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query("""
            select new com.dj.ems.dto.AuditLogResponse(l.id, l.action, l.entityType, l.entityId, l.performedBy,
                l.details, l.ipAddress, l.performedAt)
            from AuditLog l
            where (:entityType is null or l.entityType = :entityType)
                and (:performedBy is null or l.performedBy = :performedBy)
            """)
    Page<AuditLogResponse> search(String entityType, String performedBy, Pageable page);
}
