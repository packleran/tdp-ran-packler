package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.response.AuditLogResponse;
import com.att.tdp.issueflow.service.AuditLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogQueryService auditLogQueryService;

    @GetMapping
    public ResponseEntity<List<AuditLogResponse>> getLogs(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        if (page != null || pageSize != null) {
            int resolvedPage = page != null ? page : 1;
            int resolvedPageSize = pageSize != null ? pageSize : 50;
            return ResponseEntity.ok(auditLogQueryService.getLogs(
                    entityType, entityId, action, actor, resolvedPage, resolvedPageSize));
        }
        return ResponseEntity.ok(auditLogQueryService.getLogs(entityType, entityId, action, actor));
    }
}
