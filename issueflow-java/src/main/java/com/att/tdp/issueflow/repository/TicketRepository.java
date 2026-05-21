package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.TicketStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findAllByProjectIdAndDeletedFalse(Long projectId);
    List<Ticket> findAllByProjectIdAndDeletedTrue(Long projectId);
    Optional<Ticket> findByIdAndDeletedFalse(Long id);

    @Query("SELECT t FROM Ticket t WHERE t.project.id = :projectId AND t.deleted = false AND t.project.deleted = false")
    List<Ticket> findAllVisibleByProjectId(@Param("projectId") Long projectId);

    @Query("SELECT t FROM Ticket t WHERE t.id = :id AND t.deleted = false AND t.project.deleted = false")
    Optional<Ticket> findVisibleById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.id = :id AND t.deleted = false AND t.project.deleted = false")
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.project.id = :projectId AND t.deleted = false AND t.project.deleted = false ORDER BY t.id")
    List<Ticket> lockVisibleByProjectId(@Param("projectId") Long projectId);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.assignee.id = :userId AND t.project.id = :projectId AND t.status != :doneStatus AND t.deleted = false AND t.project.deleted = false")
    long countOpenTicketsByAssigneeAndProject(@Param("userId") Long userId, @Param("projectId") Long projectId, @Param("doneStatus") TicketStatus doneStatus);

    @Query("SELECT t.assignee.id, COUNT(t) FROM Ticket t WHERE t.project.id = :projectId AND t.status != 'DONE' AND t.deleted = false AND t.project.deleted = false AND t.assignee IS NOT NULL GROUP BY t.assignee.id")
    List<Object[]> countOpenTicketsByProject(@Param("projectId") Long projectId);

    @Query("SELECT t FROM Ticket t WHERE t.dueDate IS NOT NULL AND t.dueDate < :now AND t.status != 'DONE' AND t.deleted = false AND t.project.deleted = false")
    List<Ticket> findOverdueTickets(@Param("now") LocalDateTime now);

    @Query(value = """
            SELECT t.*
            FROM tickets t
            JOIN projects p ON p.id = t.project_id
            WHERE t.due_date IS NOT NULL
              AND t.due_date < :now
              AND t.status != 'DONE'
              AND t.deleted = false
              AND p.deleted = false
            FOR UPDATE OF t SKIP LOCKED
            """, nativeQuery = true)
    List<Ticket> findOverdueTicketsForUpdate(@Param("now") LocalDateTime now);
}
