package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.Attachment;
import lombok.Data;

@Data
public class AttachmentResponse {
    private Long id;
    private Long ticketId;
    private String filename;
    private String contentType;

    public static AttachmentResponse from(Attachment a) {
        AttachmentResponse r = new AttachmentResponse();
        r.id = a.getId();
        r.ticketId = a.getTicket().getId();
        r.filename = a.getFilename();
        r.contentType = a.getContentType();
        return r;
    }
}
