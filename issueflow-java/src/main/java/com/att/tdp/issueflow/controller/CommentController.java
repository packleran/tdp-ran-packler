package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.request.AddCommentRequest;
import com.att.tdp.issueflow.dto.request.UpdateCommentRequest;
import com.att.tdp.issueflow.dto.response.CommentResponse;
import com.att.tdp.issueflow.security.SecurityUtils;
import com.att.tdp.issueflow.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public ResponseEntity<List<CommentResponse>> getAll(@PathVariable Long ticketId) {
        return ResponseEntity.ok(commentService.getCommentsForTicket(ticketId));
    }

    @PostMapping
    public ResponseEntity<CommentResponse> add(@PathVariable Long ticketId,
                                                @Valid @RequestBody AddCommentRequest req) {
        return ResponseEntity.ok(commentService.addComment(ticketId, req, SecurityUtils.currentUserId()));
    }

    @PatchMapping("/{commentId}")
    public ResponseEntity<CommentResponse> update(@PathVariable Long ticketId,
                                                   @PathVariable Long commentId,
                                                   @Valid @RequestBody UpdateCommentRequest req) {
        return ResponseEntity.ok(commentService.updateComment(ticketId, commentId, req, SecurityUtils.currentUserId()));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable Long ticketId,
                                       @PathVariable Long commentId) {
        commentService.deleteComment(ticketId, commentId, SecurityUtils.currentUserId());
        return ResponseEntity.ok().build();
    }
}
