package com.att.tdp.issueflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class MentionsPageResponse {
    private List<CommentResponse> data;
    private long total;
    private int page;
}
