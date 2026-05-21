package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.entity.AuditLog;
import com.att.tdp.issueflow.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(String action, String entityType, Long entityId, Long performedBy, String actor, String details) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setPerformedBy(performedBy);
        log.setActor(actor);
        log.setTimestamp(LocalDateTime.now());
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    public void logUser(String action, Long entityId, Long performedBy) {
        log(action, "USER", entityId, performedBy, "USER", null);
    }

    public void logProject(String action, Long entityId, Long performedBy) {
        log(action, "PROJECT", entityId, performedBy, "USER", null);
    }

    public void logTicket(String action, Long entityId, Long performedBy) {
        log(action, "TICKET", entityId, performedBy, "USER", null);
    }

    public void logComment(String action, Long entityId, Long performedBy) {
        log(action, "COMMENT", entityId, performedBy, "USER", null);
    }

    public void logSystem(String action, String entityType, Long entityId, String details) {
        log(action, entityType, entityId, null, "SYSTEM", details);
    }
}
