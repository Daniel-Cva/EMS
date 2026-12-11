package com.dj.ems.dto;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonRawValue;

public record AuditLogResponse(Long id, String action, String entityType, Long entityId, String performedBy,
                               @JsonRawValue String details, String ipAddress, LocalDateTime performedAt) {}
