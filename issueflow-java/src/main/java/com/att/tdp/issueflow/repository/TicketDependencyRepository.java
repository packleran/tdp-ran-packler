package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketDependencyRepository extends JpaRepository<TicketDependency, Long> {
    List<TicketDependency> findAllByTicketId(Long ticketId);
    Optional<TicketDependency> findByTicketIdAndBlockerId(Long ticketId, Long blockerId);
    boolean existsByTicketIdAndBlockerId(Long ticketId, Long blockerId);
    long countByTicketIdAndBlockerStatusNot(Long ticketId, com.att.tdp.issueflow.enums.TicketStatus status);

    @Query("""
            SELECT d.blocker FROM TicketDependency d
            WHERE d.ticket.id = :ticketId
              AND d.ticket.deleted = false
              AND d.ticket.project.deleted = false
              AND d.blocker.deleted = false
              AND d.blocker.project.deleted = false
            """)
    List<Ticket> findVisibleBlockersByTicketId(@Param("ticketId") Long ticketId);

    @Query("""
            SELECT COUNT(d) FROM TicketDependency d
            WHERE d.ticket.id = :ticketId
              AND d.ticket.deleted = false
              AND d.ticket.project.deleted = false
              AND d.blocker.deleted = false
              AND d.blocker.project.deleted = false
              AND d.blocker.status != :status
            """)
    long countVisibleBlockersWithStatusNot(@Param("ticketId") Long ticketId,
                                           @Param("status") com.att.tdp.issueflow.enums.TicketStatus status);
}
