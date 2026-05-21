package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.User;
import lombok.Data;

@Data
public class MentionedUserResponse {
    private Long id;
    private String username;
    private String fullName;

    public static MentionedUserResponse from(User user) {
        MentionedUserResponse r = new MentionedUserResponse();
        r.id = user.getId();
        r.username = user.getUsername();
        r.fullName = user.getFullName();
        return r;
    }
}
