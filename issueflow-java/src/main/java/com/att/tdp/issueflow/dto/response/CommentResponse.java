package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.Comment;
import com.att.tdp.issueflow.entity.CommentMention;
import lombok.Data;

import java.util.List;

@Data
public class CommentResponse {
    private Long id;
    private Long ticketId;
    private Long authorId;
    private String content;
    private List<MentionedUserResponse> mentionedUsers;

    public static CommentResponse from(Comment comment, List<CommentMention> mentions) {
        CommentResponse r = new CommentResponse();
        r.id = comment.getId();
        r.ticketId = comment.getTicket().getId();
        r.authorId = comment.getAuthor().getId();
        r.content = comment.getContent();
        r.mentionedUsers = mentions.stream()
                .map(m -> MentionedUserResponse.from(m.getMentionedUser()))
                .toList();
        return r;
    }
}
