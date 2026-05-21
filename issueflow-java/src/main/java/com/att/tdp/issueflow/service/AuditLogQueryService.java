package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.response.AuditLogResponse;
import com.att.tdp.issueflow.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogQueryService {

    private final AuditLogRepository auditLogRepository;

    public List<AuditLogResponse> getLogs(String entityType, Long entityId, String action, String actor) {
        return auditLogRepository.findWithFilters(entityType, entityId, action, actor)
                .stream().map(AuditLogResponse::from).toList();
    }

    public List<AuditLogResponse> getLogs(String entityType, Long entityId, String action, String actor,
                                          int page, int pageSize) {
        if (page < 1) {
            throw new IllegalArgumentException("page must be greater than or equal to 1");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("pageSize must be between 1 and 100");
        }
        return auditLogRepository.findWithFilters(entityType, entityId, action, actor,
                        PageRequest.of(page - 1, pageSize))
                .stream().map(AuditLogResponse::from).toList();
    }
}
