package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.AddDependencyRequest;
import com.att.tdp.issueflow.dto.request.CreateTicketRequest;
import com.att.tdp.issueflow.dto.request.UpdateTicketRequest;
import com.att.tdp.issueflow.dto.response.DependencyResponse;
import com.att.tdp.issueflow.dto.response.ImportResultResponse;
import com.att.tdp.issueflow.dto.response.TicketResponse;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketDependencyRepository dependencyRepository;
    private final AuditLogService auditLogService;

    public List<TicketResponse> getTicketsByProject(Long projectId) {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
        return ticketRepository.findAllVisibleByProjectId(projectId)
                .stream().map(TicketResponse::from).toList();
    }

    public TicketResponse getTicketById(Long id) {
        return TicketResponse.from(findActiveById(id));
    }

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest req, Long actorId) {
        Project project = projectRepository.findByIdAndDeletedFalse(req.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project", req.getProjectId()));

        Ticket ticket = new Ticket();
        ticket.setTitle(req.getTitle());
        ticket.setDescription(req.getDescription());
        ticket.setStatus(req.getStatus());
        ticket.setPriority(req.getPriority());
        ticket.setType(req.getType());
        ticket.setProject(project);
        ticket.setDueDate(req.getDueDate());

        boolean autoAssigned = false;
        User autoAssignee = null;
        if (req.getAssigneeId() != null) {
            User assignee = userRepository.findById(req.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", req.getAssigneeId()));
            ticket.setAssignee(assignee);
            ticket.setManualPrioritySet(false);
        } else {
            autoAssignee = autoAssign(project.getId());
            autoAssigned = autoAssignee != null;
            ticket.setAssignee(autoAssignee);
        }

        ticket = ticketRepository.save(ticket);
        auditLogService.logTicket("CREATE", ticket.getId(), actorId);
        if (autoAssigned) {
            auditLogService.logSystem("AUTO_ASSIGN", "TICKET", ticket.getId(),
                    "Auto-assigned to userId=" + autoAssignee.getId() + " in projectId=" + project.getId());
        }
        return TicketResponse.from(ticket);
    }

    @Transactional
    public TicketResponse updateTicket(Long id, UpdateTicketRequest req, Long actorId) {
        Ticket ticket = ticketRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));

        if (ticket.getStatus() == TicketStatus.DONE) {
            throw new BusinessRuleException("Cannot update a ticket that is already DONE");
        }

        if (req.getStatus() != null && req.getStatus() != ticket.getStatus()) {
            if (!ticket.getStatus().canTransitionTo(req.getStatus())) {
                throw new BusinessRuleException(
                        "Invalid status transition: " + ticket.getStatus() + " → " + req.getStatus());
            }
            if (req.getStatus() == TicketStatus.DONE) {
                long blockers = dependencyRepository.countVisibleBlockersWithStatusNot(id, TicketStatus.DONE);
                if (blockers > 0) {
                    throw new BusinessRuleException("Cannot close ticket: it has " + blockers + " unresolved blocker(s)");
                }
            }
            ticket.setStatus(req.getStatus());
        }

        if (req.getTitle() != null) ticket.setTitle(req.getTitle());
        if (req.getDescription() != null) ticket.setDescription(req.getDescription());

        if (req.getPriority() != null && req.getPriority() != ticket.getPriority()) {
            ticket.setPriority(req.getPriority());
            ticket.setManualPrioritySet(false);
            ticket.setOverdue(false);
        }

        if (req.getAssigneeId() != null) {
            User assignee = userRepository.findById(req.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", req.getAssigneeId()));
            ticket.setAssignee(assignee);
        }

        if (req.getDueDate() != null) ticket.setDueDate(req.getDueDate());

        ticket = ticketRepository.save(ticket);
        auditLogService.logTicket("UPDATE", id, actorId);
        return TicketResponse.from(ticket);
    }

    @Transactional
    public void softDeleteTicket(Long id, Long actorId) {
        Ticket ticket = findActiveById(id);
        ticket.setDeleted(true);
        ticket.setDeletedAt(LocalDateTime.now());
        ticketRepository.save(ticket);
        auditLogService.logTicket("DELETE", id, actorId);
    }

    public List<TicketResponse> getDeletedTickets(Long projectId) {
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
        return ticketRepository.findAllByProjectIdAndDeletedTrue(projectId)
                .stream().map(TicketResponse::from).toList();
    }

    @Transactional
    public TicketResponse restoreTicket(Long id, Long actorId) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
        if (!ticket.isDeleted()) throw new BusinessRuleException("Ticket is not deleted");
        if (ticket.getProject().isDeleted()) {
            throw new BusinessRuleException("Cannot restore ticket while its project is deleted");
        }
        ticket.setDeleted(false);
        ticket.setDeletedAt(null);
        ticket = ticketRepository.save(ticket);
        auditLogService.logTicket("RESTORE", id, actorId);
        return TicketResponse.from(ticket);
    }

    // Dependencies

    @Transactional
    public void addDependency(Long ticketId, AddDependencyRequest req, Long actorId) {
        Ticket ticket = findActiveById(ticketId);
        Ticket blocker = findActiveById(req.getBlockedBy());

        if (!ticket.getProject().getId().equals(blocker.getProject().getId())) {
            throw new BusinessRuleException("Both tickets must belong to the same project");
        }
        if (ticketId.equals(req.getBlockedBy())) {
            throw new BusinessRuleException("A ticket cannot block itself");
        }
        ticketRepository.lockVisibleByProjectId(ticket.getProject().getId());
        if (dependencyRepository.existsByTicketIdAndBlockerId(ticketId, req.getBlockedBy())) {
            throw new BusinessRuleException("Dependency already exists");
        }
        if (wouldCreateCycle(ticketId, req.getBlockedBy())) {
            throw new BusinessRuleException("Adding this dependency would create a cycle");
        }

        TicketDependency dep = new TicketDependency();
        dep.setTicket(ticket);
        dep.setBlocker(blocker);
        dependencyRepository.save(dep);
        auditLogService.logTicket("ADD_DEPENDENCY", ticketId, actorId);
    }

    public List<DependencyResponse> getDependencies(Long ticketId) {
        findActiveById(ticketId);
        return dependencyRepository.findVisibleBlockersByTicketId(ticketId)
                .stream().map(DependencyResponse::from).toList();
    }

    @Transactional
    public void removeDependency(Long ticketId, Long blockerId, Long actorId) {
        findActiveById(ticketId);
        findActiveById(blockerId);
        TicketDependency dep = dependencyRepository.findByTicketIdAndBlockerId(ticketId, blockerId)
                .orElseThrow(() -> new ResourceNotFoundException("Dependency not found"));
        dependencyRepository.delete(dep);
        auditLogService.logTicket("REMOVE_DEPENDENCY", ticketId, actorId);
    }

    // CSV Export

    public byte[] exportTicketsCsv(Long projectId) throws IOException {
        projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
        List<Ticket> tickets = ticketRepository.findAllVisibleByProjectId(projectId);
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("id", "title", "description", "status", "priority", "type", "assigneeId")
                .build();
        try (CSVPrinter printer = new CSVPrinter(sw, format)) {
            for (Ticket t : tickets) {
                printer.printRecord(
                        t.getId(), t.getTitle(), t.getDescription(),
                        t.getStatus(), t.getPriority(), t.getType(),
                        t.getAssignee() != null ? t.getAssignee().getId() : "");
            }
        }
        return sw.toString().getBytes(StandardCharsets.UTF_8);
    }

    // CSV Import

    @Transactional
    public ImportResultResponse importTicketsCsv(MultipartFile file, Long projectId, Long actorId) throws IOException {
        Project project = projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        ImportResultResponse result = new ImportResultResponse();
        result.setErrors(new ArrayList<>());
        int created = 0, failed = 0;

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .build();
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {

            List<String> required = List.of("title", "status", "priority", "type");
            List<String> missing = required.stream()
                    .filter(h -> !parser.getHeaderNames().contains(h)).toList();
            if (!missing.isEmpty()) {
                throw new BusinessRuleException("CSV missing required headers: " + missing);
            }

            for (CSVRecord record : parser) {
                try {
                    Ticket ticket = new Ticket();
                    ticket.setTitle(record.get("title"));
                    ticket.setDescription(record.isMapped("description") ? record.get("description") : null);
                    ticket.setStatus(TicketStatus.valueOf(record.get("status")));
                    ticket.setPriority(Priority.valueOf(record.get("priority")));
                    ticket.setType(TicketType.valueOf(record.get("type")));
                    ticket.setProject(project);

                    String assigneeIdStr = record.isMapped("assigneeId") ? record.get("assigneeId") : "";
                    if (assigneeIdStr != null && !assigneeIdStr.isBlank()) {
                        Long assigneeId = Long.parseLong(assigneeIdStr);
                        User assignee = userRepository.findById(assigneeId)
                                .orElseThrow(() -> new ResourceNotFoundException("User", assigneeId));
                        ticket.setAssignee(assignee);
                    }

                    ticketRepository.save(ticket);
                    auditLogService.logTicket("CREATE", ticket.getId(), actorId);
                    created++;
                } catch (Exception e) {
                    failed++;
                    result.getErrors().add("Row " + record.getRecordNumber() + ": " + e.getMessage());
                }
            }
        }
        result.setCreated(created);
        result.setFailed(failed);
        return result;
    }

    private User autoAssign(Long projectId) {
        List<User> candidates = userRepository.findLinkedDevelopersByProjectOrderedByWorkload(projectId);
        if (candidates.isEmpty()) return null;

        return candidates.get(0);
    }

    /**
     * BFS from 'start', following existing blocker edges.
     * Returns true if 'target' is reachable — meaning adding (target → start) would create a cycle.
     */
    private boolean wouldCreateCycle(Long target, Long start) {
        Set<Long> visited = new HashSet<>();
        Queue<Long> queue = new LinkedList<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            Long current = queue.poll();
            if (current.equals(target)) return true;
            if (!visited.add(current)) continue;

            dependencyRepository.findAllByTicketId(current)
                    .forEach(dep -> queue.add(dep.getBlocker().getId()));
        }
        return false;
    }

    public Ticket findActiveById(Long id) {
        return ticketRepository.findVisibleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }
}
