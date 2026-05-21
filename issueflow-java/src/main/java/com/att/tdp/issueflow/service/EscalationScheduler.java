package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EscalationScheduler {

    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void escalateOverdueTickets() {
        List<Ticket> overdueTickets = ticketRepository.findOverdueTicketsForUpdate(LocalDateTime.now());

        for (Ticket ticket : overdueTickets) {
            if (ticket.isManualPrioritySet()) {
                ticket.setManualPrioritySet(false);
            }

            Priority current = ticket.getPriority();
            if (current.isCritical()) {
                if (!ticket.isOverdue()) {
                    ticket.setOverdue(true);
                    ticketRepository.save(ticket);
                    auditLogService.logSystem("ESCALATE", "TICKET", ticket.getId(),
                            "Ticket marked as overdue (already CRITICAL)");
                }
            } else {
                Priority next = current.next();
                ticket.setPriority(next);
                if (next.isCritical()) {
                    ticket.setOverdue(true);
                }
                ticketRepository.save(ticket);
                auditLogService.logSystem("ESCALATE", "TICKET", ticket.getId(),
                        "Priority escalated from " + current + " to " + next);
            }
        }

        if (!overdueTickets.isEmpty()) {
            log.info("Escalated {} overdue tickets", overdueTickets.size());
        }
    }
}
