package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.Comment;
import com.att.tdp.issueflow.entity.CommentMention;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommentMentionRepository extends JpaRepository<CommentMention, Long> {
    @Query("""
            SELECT cm FROM CommentMention cm
            JOIN FETCH cm.mentionedUser
            WHERE cm.comment.id IN :commentIds
            """)
    List<CommentMention> findAllByCommentIdInWithUsers(@Param("commentIds") Collection<Long> commentIds);

    void deleteAllByComment(Comment comment);

    @Query(value = """
            SELECT cm.comment FROM CommentMention cm
            WHERE cm.mentionedUser.id = :userId
              AND cm.comment.ticket.deleted = false
              AND cm.comment.ticket.project.deleted = false
            ORDER BY cm.comment.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(cm.comment) FROM CommentMention cm
            WHERE cm.mentionedUser.id = :userId
              AND cm.comment.ticket.deleted = false
              AND cm.comment.ticket.project.deleted = false
            """)
    Page<Comment> findCommentsByMentionedUserId(@Param("userId") Long userId, Pageable pageable);
}
