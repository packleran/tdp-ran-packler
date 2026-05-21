package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:entityType IS NULL OR a.entityType = :entityType) AND " +
           "(:entityId IS NULL OR a.entityId = :entityId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:actor IS NULL OR a.actor = :actor) " +
           "ORDER BY a.timestamp DESC")
    List<AuditLog> findWithFilters(@Param("entityType") String entityType,
                                   @Param("entityId") Long entityId,
                                   @Param("action") String action,
                                   @Param("actor") String actor);

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:entityType IS NULL OR a.entityType = :entityType) AND " +
           "(:entityId IS NULL OR a.entityId = :entityId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:actor IS NULL OR a.actor = :actor) " +
           "ORDER BY a.timestamp DESC")
    Page<AuditLog> findWithFilters(@Param("entityType") String entityType,
                                   @Param("entityId") Long entityId,
                                   @Param("action") String action,
                                   @Param("actor") String actor,
                                   Pageable pageable);
}
