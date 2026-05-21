package com.att.tdp.issueflow.enums;

public enum TicketStatus {
    TODO(0), IN_PROGRESS(1), IN_REVIEW(2), DONE(3);

    private final int order;

    TicketStatus(int order) {
        this.order = order;
    }

    public boolean canTransitionTo(TicketStatus next) {
        return next.order == this.order + 1;
    }
}
