package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.request.AddDependencyRequest;
import com.att.tdp.issueflow.dto.request.CreateTicketRequest;
import com.att.tdp.issueflow.dto.request.UpdateTicketRequest;
import com.att.tdp.issueflow.dto.response.DependencyResponse;
import com.att.tdp.issueflow.dto.response.ImportResultResponse;
import com.att.tdp.issueflow.dto.response.TicketResponse;
import com.att.tdp.issueflow.security.SecurityUtils;
import com.att.tdp.issueflow.service.AttachmentService;
import com.att.tdp.issueflow.dto.response.AttachmentResponse;
import com.att.tdp.issueflow.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final AttachmentService attachmentService;

    @GetMapping
    public ResponseEntity<List<TicketResponse>> getByProject(@RequestParam Long projectId) {
        return ResponseEntity.ok(ticketService.getTicketsByProject(projectId));
    }

    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TicketResponse>> getDeleted(@RequestParam Long projectId) {
        return ResponseEntity.ok(ticketService.getDeletedTickets(projectId));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Long projectId) throws IOException {
        byte[] csv = ticketService.exportTicketsCsv(projectId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=tickets.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @PostMapping("/import")
    public ResponseEntity<ImportResultResponse> importCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam("projectId") Long projectId) throws IOException {
        return ResponseEntity.ok(ticketService.importTicketsCsv(file, projectId, SecurityUtils.currentUserId()));
    }

    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketResponse> getById(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ticketService.getTicketById(ticketId));
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest req) {
        return ResponseEntity.ok(ticketService.createTicket(req, SecurityUtils.currentUserId()));
    }

    @PatchMapping("/{ticketId}")
    public ResponseEntity<TicketResponse> update(@PathVariable Long ticketId,
                                                  @RequestBody UpdateTicketRequest req) {
        return ResponseEntity.ok(ticketService.updateTicket(ticketId, req, SecurityUtils.currentUserId()));
    }

    @DeleteMapping("/{ticketId}")
    public ResponseEntity<Void> delete(@PathVariable Long ticketId) {
        ticketService.softDeleteTicket(ticketId, SecurityUtils.currentUserId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{ticketId}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TicketResponse> restore(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ticketService.restoreTicket(ticketId, SecurityUtils.currentUserId()));
    }

    // Dependencies

    @PostMapping("/{ticketId}/dependencies")
    public ResponseEntity<Void> addDependency(@PathVariable Long ticketId,
                                               @Valid @RequestBody AddDependencyRequest req) {
        ticketService.addDependency(ticketId, req, SecurityUtils.currentUserId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{ticketId}/dependencies")
    public ResponseEntity<List<DependencyResponse>> getDependencies(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ticketService.getDependencies(ticketId));
    }

    @DeleteMapping("/{ticketId}/dependencies/{blockerId}")
    public ResponseEntity<Void> removeDependency(@PathVariable Long ticketId,
                                                  @PathVariable Long blockerId) {
        ticketService.removeDependency(ticketId, blockerId, SecurityUtils.currentUserId());
        return ResponseEntity.ok().build();
    }

    // Attachments

    @GetMapping("/{ticketId}/attachments")
    public ResponseEntity<List<AttachmentResponse>> listAttachments(@PathVariable Long ticketId) {
        return ResponseEntity.ok(attachmentService.list(ticketId));
    }

    @PostMapping("/{ticketId}/attachments")
    public ResponseEntity<AttachmentResponse> uploadAttachment(@PathVariable Long ticketId,
                                                                @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(attachmentService.upload(ticketId, file, SecurityUtils.currentUserId()));
    }

    @DeleteMapping("/{ticketId}/attachments/{attachmentId}")
    public ResponseEntity<Void> deleteAttachment(@PathVariable Long ticketId,
                                                  @PathVariable Long attachmentId) {
        attachmentService.delete(ticketId, attachmentId, SecurityUtils.currentUserId());
        return ResponseEntity.ok().build();
    }
}
