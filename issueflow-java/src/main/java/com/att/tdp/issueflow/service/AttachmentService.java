package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.response.AttachmentResponse;
import com.att.tdp.issueflow.entity.Attachment;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.AttachmentRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/png", "image/jpeg", "application/pdf", "text/plain");
    private static final long MAX_SIZE = 10 * 1024 * 1024;

    private final AttachmentRepository attachmentRepository;
    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public AttachmentResponse upload(Long ticketId, MultipartFile file, Long actorId) throws IOException {
        Ticket ticket = ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));

        if (file.getSize() > MAX_SIZE) {
            throw new BusinessRuleException("File size exceeds 10 MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BusinessRuleException("File type not allowed. Allowed types: " + ALLOWED_TYPES);
        }

        Attachment attachment = new Attachment();
        attachment.setTicket(ticket);
        attachment.setFilename(file.getOriginalFilename());
        attachment.setContentType(contentType);
        attachment.setFileData(file.getBytes());
        attachment = attachmentRepository.save(attachment);

        auditLogService.log("UPLOAD_ATTACHMENT", "ATTACHMENT", attachment.getId(), actorId, "USER",
                "filename=" + file.getOriginalFilename());
        return AttachmentResponse.from(attachment);
    }

    public List<AttachmentResponse> list(Long ticketId) {
        ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        return attachmentRepository.findAllByTicketId(ticketId).stream()
                .map(AttachmentResponse::from).toList();
    }

    @Transactional
    public void delete(Long ticketId, Long attachmentId, Long actorId) {
        ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", attachmentId));
        if (!attachment.getTicket().getId().equals(ticketId)) {
            throw new ResourceNotFoundException("Attachment not found for this ticket");
        }
        attachmentRepository.delete(attachment);
        auditLogService.log("DELETE_ATTACHMENT", "ATTACHMENT", attachmentId, actorId, "USER", null);
    }
}
