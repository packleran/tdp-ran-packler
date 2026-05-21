package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EscalationSchedulerTest {

    @Mock TicketRepository ticketRepository;
    @Mock AuditLogService auditLogService;

    @InjectMocks EscalationScheduler scheduler;

    private Ticket makeTicket(Priority priority) {
        User user = new User();
        user.setId(1L);
        Project project = new Project();
        project.setId(1L);
        project.setOwner(user);

        Ticket t = new Ticket();
        t.setId(1L);
        t.setTitle("test");
        t.setStatus(TicketStatus.IN_PROGRESS);
        t.setType(TicketType.BUG);
        t.setPriority(priority);
        t.setProject(project);
        t.setDueDate(LocalDateTime.now().minusDays(1));
        return t;
    }

    @Test
    void escalation_lowToMedium() {
        Ticket t = makeTicket(Priority.LOW);
        when(ticketRepository.findOverdueTicketsForUpdate(any())).thenReturn(List.of(t));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.escalateOverdueTickets();

        assertThat(t.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(t.isOverdue()).isFalse();
    }

    @Test
    void escalation_highToCritical_setsOverdue() {
        Ticket t = makeTicket(Priority.HIGH);
        when(ticketRepository.findOverdueTicketsForUpdate(any())).thenReturn(List.of(t));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.escalateOverdueTickets();

        assertThat(t.getPriority()).isEqualTo(Priority.CRITICAL);
        assertThat(t.isOverdue()).isTrue();
    }

    @Test
    void escalation_alreadyCritical_onlyMarksOverdue() {
        Ticket t = makeTicket(Priority.CRITICAL);
        when(ticketRepository.findOverdueTicketsForUpdate(any())).thenReturn(List.of(t));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.escalateOverdueTickets();

        assertThat(t.getPriority()).isEqualTo(Priority.CRITICAL);
        assertThat(t.isOverdue()).isTrue();
    }

    @Test
    void escalation_manualPrioritySet_reEvaluatesImmediatelyAndClearsFlag() {
        Ticket t = makeTicket(Priority.LOW);
        t.setManualPrioritySet(true);
        when(ticketRepository.findOverdueTicketsForUpdate(any())).thenReturn(List.of(t));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.escalateOverdueTickets();

        assertThat(t.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(t.isManualPrioritySet()).isFalse();
        verify(ticketRepository, times(1)).save(t);
    }
}
