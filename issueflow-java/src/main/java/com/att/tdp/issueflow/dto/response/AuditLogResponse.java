package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.AuditLog;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditLogResponse {
    private Long id;
    private String action;
    private String entityType;
    private Long entityId;
    private Long performedBy;
    private String actor;
    private LocalDateTime timestamp;
    private String details;

    public static AuditLogResponse from(AuditLog log) {
        AuditLogResponse r = new AuditLogResponse();
        r.id = log.getId();
        r.action = log.getAction();
        r.entityType = log.getEntityType();
        r.entityId = log.getEntityId();
        r.performedBy = log.getPerformedBy();
        r.actor = log.getActor();
        r.timestamp = log.getTimestamp();
        r.details = log.getDetails();
        return r;
    }
}
