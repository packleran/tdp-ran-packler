package com.att.tdp.issueflow.dto.response;

import lombok.Data;

import java.util.List;

@Data
public class ImportResultResponse {
    private int created;
    private int failed;
    private List<String> errors;
}
