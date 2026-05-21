package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.AddDependencyRequest;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DependencyServiceTest {

    @Mock TicketRepository ticketRepository;
    @Mock ProjectRepository projectRepository;
    @Mock UserRepository userRepository;
    @Mock TicketDependencyRepository dependencyRepository;
    @Mock AuditLogService auditLogService;

    @InjectMocks TicketService ticketService;

    private Project project;

    @BeforeEach
    void setUp() {
        User owner = new User();
        owner.setId(1L);
        project = new Project();
        project.setId(1L);
        project.setOwner(owner);
    }

    private Ticket ticket(Long id) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setTitle("Ticket " + id);
        t.setStatus(TicketStatus.TODO);
        t.setPriority(Priority.MEDIUM);
        t.setType(TicketType.FEATURE);
        t.setProject(project);
        return t;
    }

    private TicketDependency dep(Ticket ticket, Ticket blocker) {
        TicketDependency d = new TicketDependency();
        d.setTicket(ticket);
        d.setBlocker(blocker);
        return d;
    }

    @Test
    void addDependency_selfLoop_throwsBusinessRule() {
        Ticket a = ticket(1L);
        when(ticketRepository.findVisibleById(1L)).thenReturn(Optional.of(a));

        AddDependencyRequest req = new AddDependencyRequest();
        req.setBlockedBy(1L);

        assertThatThrownBy(() -> ticketService.addDependency(1L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("itself");
    }

    @Test
    void addDependency_directCycle_throwsBusinessRule() {
        // A blocked by B already exists. Now trying B blocked by A — direct cycle.
        Ticket a = ticket(1L);
        Ticket b = ticket(2L);

        when(ticketRepository.findVisibleById(2L)).thenReturn(Optional.of(b));
        when(ticketRepository.findVisibleById(1L)).thenReturn(Optional.of(a));
        when(dependencyRepository.existsByTicketIdAndBlockerId(2L, 1L)).thenReturn(false);
        // BFS from 1: finds dep(a,b) — b.id=2 equals target, cycle detected immediately
        when(dependencyRepository.findAllByTicketId(1L)).thenReturn(List.of(dep(a, b)));
        // BFS stops when it reaches 2 (the target), so findAllByTicketId(2) is never called

        AddDependencyRequest req = new AddDependencyRequest();
        req.setBlockedBy(1L); // trying: B blocked by A

        assertThatThrownBy(() -> ticketService.addDependency(2L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cycle");
    }

    @Test
    void addDependency_transitiveChainCycle_throwsBusinessRule() {
        // A→B, B→C already exist. Now trying C→A — transitive cycle.
        Ticket a = ticket(1L);
        Ticket b = ticket(2L);
        Ticket c = ticket(3L);

        when(ticketRepository.findVisibleById(3L)).thenReturn(Optional.of(c));
        when(ticketRepository.findVisibleById(1L)).thenReturn(Optional.of(a));
        when(dependencyRepository.existsByTicketIdAndBlockerId(3L, 1L)).thenReturn(false);

        // BFS from 1 (the proposed blocker): 1→2→3 — reaches target(3)
        when(dependencyRepository.findAllByTicketId(1L)).thenReturn(List.of(dep(a, b)));
        when(dependencyRepository.findAllByTicketId(2L)).thenReturn(List.of(dep(b, c)));
        // BFS stops when it reaches 3 (the target), so findAllByTicketId(3) is never called

        AddDependencyRequest req = new AddDependencyRequest();
        req.setBlockedBy(1L); // trying: C blocked by A

        assertThatThrownBy(() -> ticketService.addDependency(3L, req, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cycle");
    }

    @Test
    void addDependency_noCycle_succeeds() {
        Ticket a = ticket(1L);
        Ticket b = ticket(2L);

        when(ticketRepository.findVisibleById(1L)).thenReturn(Optional.of(a));
        when(ticketRepository.findVisibleById(2L)).thenReturn(Optional.of(b));
        when(dependencyRepository.existsByTicketIdAndBlockerId(1L, 2L)).thenReturn(false);
        when(dependencyRepository.findAllByTicketId(2L)).thenReturn(List.of()); // B has no blockers
        when(dependencyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AddDependencyRequest req = new AddDependencyRequest();
        req.setBlockedBy(2L);

        assertThatCode(() -> ticketService.addDependency(1L, req, 1L))
                .doesNotThrowAnyException();
    }
}
