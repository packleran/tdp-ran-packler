package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.Priority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TicketResponse {
    private Long id;
    private String title;
    private String description;
    private TicketStatus status;
    private Priority priority;
    private TicketType type;
    private Long projectId;
    private Long assigneeId;
    private LocalDateTime dueDate;
    private boolean isOverdue;

    public static TicketResponse from(Ticket ticket) {
        TicketResponse r = new TicketResponse();
        r.id = ticket.getId();
        r.title = ticket.getTitle();
        r.description = ticket.getDescription();
        r.status = ticket.getStatus();
        r.priority = ticket.getPriority();
        r.type = ticket.getType();
        r.projectId = ticket.getProject().getId();
        r.assigneeId = ticket.getAssignee() != null ? ticket.getAssignee().getId() : null;
        r.dueDate = ticket.getDueDate();
        r.isOverdue = ticket.isOverdue();
        return r;
    }
}
