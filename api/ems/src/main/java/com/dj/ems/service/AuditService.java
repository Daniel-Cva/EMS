package com.dj.ems.service;

import java.util.List;
import java.util.Map;

import com.dj.ems.entity.AuditLog;
import com.dj.ems.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class AuditService {
    private final AuditLogRepository logs;
    private final ObjectMapper json;

    public AuditService(AuditLogRepository logs, ObjectMapper json) {
        this.logs = logs;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String action, String entityType, Long entityId, String actor, String ipAddress,
                       List<String> changedFields) {
        String details = json.writeValueAsString(Map.of("changedFields", changedFields));
        logs.save(new AuditLog(action, entityType, entityId, actor, details, ipAddress));
    }
}
