package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.AddCommentRequest;
import com.att.tdp.issueflow.dto.request.UpdateCommentRequest;
import com.att.tdp.issueflow.dto.response.CommentResponse;
import com.att.tdp.issueflow.dto.response.MentionsPageResponse;
import com.att.tdp.issueflow.entity.Comment;
import com.att.tdp.issueflow.entity.CommentMention;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CommentMentionRepository mentionRepository;
    private final AuditLogService auditLogService;

    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9_]+)", Pattern.CASE_INSENSITIVE);

    public List<CommentResponse> getCommentsForTicket(Long ticketId) {
        ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        List<Comment> comments = commentRepository.findAllByTicketIdOrderByCreatedAtAsc(ticketId);
        if (comments.isEmpty()) return List.of();
        List<Long> ids = comments.stream().map(Comment::getId).toList();
        Map<Long, List<CommentMention>> byComment = mentionRepository.findAllByCommentIdInWithUsers(ids)
                .stream().collect(Collectors.groupingBy(m -> m.getComment().getId()));
        return comments.stream()
                .map(c -> CommentResponse.from(c, byComment.getOrDefault(c.getId(), List.of())))
                .toList();
    }

    @Transactional
    public CommentResponse addComment(Long ticketId, AddCommentRequest req, Long actorId) {
        Ticket ticket = ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        if (!req.getAuthorId().equals(actorId)) {
            throw new AccessDeniedException("Comment author must match the authenticated user");
        }
        User author = userRepository.findById(req.getAuthorId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.getAuthorId()));

        Comment comment = new Comment();
        comment.setTicket(ticket);
        comment.setAuthor(author);
        comment.setContent(req.getContent());
        comment = commentRepository.save(comment);

        List<CommentMention> mentions = saveMentions(comment, req.getContent());
        auditLogService.logComment("CREATE", comment.getId(), actorId);
        return CommentResponse.from(comment, mentions);
    }

    @Transactional
    public CommentResponse updateComment(Long ticketId, Long commentId, UpdateCommentRequest req, Long actorId) {
        ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));

        if (!comment.getTicket().getId().equals(ticketId)) {
            throw new ResourceNotFoundException("Comment not found for this ticket");
        }

        comment.setContent(req.getContent());
        comment = commentRepository.save(comment);

        mentionRepository.deleteAllByComment(comment);
        List<CommentMention> mentions = saveMentions(comment, req.getContent());

        auditLogService.logComment("UPDATE", commentId, actorId);
        return CommentResponse.from(comment, mentions);
    }

    @Transactional
    public void deleteComment(Long ticketId, Long commentId, Long actorId) {
        ticketRepository.findVisibleById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));
        if (!comment.getTicket().getId().equals(ticketId)) {
            throw new ResourceNotFoundException("Comment not found for this ticket");
        }
        mentionRepository.deleteAllByComment(comment);
        commentRepository.delete(comment);
        auditLogService.logComment("DELETE", commentId, actorId);
    }

    public MentionsPageResponse getMentionsForUser(Long userId, int page, int pageSize) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (page < 1) {
            throw new IllegalArgumentException("page must be greater than or equal to 1");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("pageSize must be between 1 and 100");
        }
        Page<Comment> commentsPage = mentionRepository.findCommentsByMentionedUserId(
                userId, PageRequest.of(page - 1, pageSize));
        List<Comment> pageComments = commentsPage.getContent();
        long total = commentsPage.getTotalElements();
        if (pageComments.isEmpty()) return new MentionsPageResponse(List.of(), total, page);
        List<Long> ids = pageComments.stream().map(Comment::getId).toList();
        Map<Long, List<CommentMention>> byComment = mentionRepository.findAllByCommentIdInWithUsers(ids)
                .stream().collect(Collectors.groupingBy(m -> m.getComment().getId()));
        List<CommentResponse> data = pageComments.stream()
                .map(c -> CommentResponse.from(c, byComment.getOrDefault(c.getId(), List.of())))
                .toList();
        return new MentionsPageResponse(data, total, page);
    }

    private List<CommentMention> saveMentions(Comment comment, String content) {
        Set<String> usernames = extractMentionedUsernames(content);
        if (usernames.isEmpty()) return List.of();

        return userRepository.findByUsernameIgnoreCaseIn(usernames).stream()
                .map(user -> {
                    CommentMention mention = new CommentMention();
                    mention.setComment(comment);
                    mention.setMentionedUser(user);
                    return mentionRepository.save(mention);
                })
                .toList();
    }

    private Set<String> extractMentionedUsernames(String content) {
        Set<String> usernames = new HashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            usernames.add(matcher.group(1).toLowerCase());
        }
        return usernames;
    }
}
