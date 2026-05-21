package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.TicketStatus;
import lombok.Data;

@Data
public class DependencyResponse {
    private Long id;
    private String title;
    private TicketStatus status;

    public static DependencyResponse from(Ticket ticket) {
        DependencyResponse r = new DependencyResponse();
        r.id = ticket.getId();
        r.title = ticket.getTitle();
        r.status = ticket.getStatus();
        return r;
    }
}
