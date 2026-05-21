package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.CreateTicketRequest;
import com.att.tdp.issueflow.dto.request.UpdateTicketRequest;
import com.att.tdp.issueflow.dto.response.TicketResponse;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.Role;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock TicketRepository ticketRepository;
    @Mock ProjectRepository projectRepository;
    @Mock UserRepository userRepository;
    @Mock TicketDependencyRepository dependencyRepository;
    @Mock AuditLogService auditLogService;

    @InjectMocks TicketService ticketService;

    private Project project;
    private User user;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("developer");
        user.setRole(Role.DEVELOPER);

        project = new Project();
        project.setId(1L);
        project.setName("Test Project");
        project.setOwner(user);

        ticket = new Ticket();
        ticket.setId(1L);
        ticket.setTitle("Fix bug");
        ticket.setStatus(TicketStatus.TODO);
        ticket.setPriority(Priority.HIGH);
        ticket.setType(TicketType.BUG);
        ticket.setProject(project);
        ticket.setAssignee(user);
    }

    @Test
    void getTicketById_notFound_throwsException() {
        when(ticketRepository.findVisibleById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ticketService.getTicketById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void updateTicket_doneTicket_throwsBusinessRule() {
        ticket.setStatus(TicketStatus.DONE);
        when(ticketRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setTitle("new title");

        assertThatThrownBy(() -> ticketService.updateTicket(1L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DONE");
    }

    @Test
    void updateTicket_invalidStatusTransition_throwsBusinessRule() {
        ticket.setStatus(TicketStatus.TODO);
        when(ticketRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setStatus(TicketStatus.DONE); // skip IN_PROGRESS and IN_REVIEW

        assertThatThrownBy(() -> ticketService.updateTicket(1L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Invalid status transition");
    }

    @Test
    void updateTicket_validForwardTransition_succeeds() {
        ticket.setStatus(TicketStatus.TODO);
        when(ticketRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setStatus(TicketStatus.IN_PROGRESS);

        TicketResponse response = ticketService.updateTicket(1L, req, 1L);
        assertThat(response.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void updateTicket_toDone_withBlockers_throwsBusinessRule() {
        ticket.setStatus(TicketStatus.IN_REVIEW);
        when(ticketRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(dependencyRepository.countVisibleBlockersWithStatusNot(1L, TicketStatus.DONE)).thenReturn(2L);

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setStatus(TicketStatus.DONE);

        assertThatThrownBy(() -> ticketService.updateTicket(1L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("blocker");
    }

    @Test
    void updateTicket_manualPriorityChange_resetsOverdue() {
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setOverdue(true);
        ticket.setPriority(Priority.CRITICAL);
        when(ticketRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateTicketRequest req = new UpdateTicketRequest();
        req.setPriority(Priority.LOW);

        TicketResponse response = ticketService.updateTicket(1L, req, 1L);
        assertThat(response.isOverdue()).isFalse();
        assertThat(response.getPriority()).isEqualTo(Priority.LOW);
        assertThat(ticket.isManualPrioritySet()).isFalse();
    }

    @Test
    void softDeleteTicket_success() {
        when(ticketRepository.findVisibleById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ticketService.softDeleteTicket(1L, 1L);

        assertThat(ticket.isDeleted()).isTrue();
        assertThat(ticket.getDeletedAt()).isNotNull();
        verify(auditLogService).logTicket("DELETE", 1L, 1L);
    }
}
