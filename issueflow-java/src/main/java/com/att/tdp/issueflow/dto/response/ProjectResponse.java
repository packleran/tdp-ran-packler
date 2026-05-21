package com.att.tdp.issueflow.dto.response;

import com.att.tdp.issueflow.entity.Project;
import lombok.Data;

@Data
public class ProjectResponse {
    private Long id;
    private String name;
    private String description;
    private Long ownerId;

    public static ProjectResponse from(Project project) {
        ProjectResponse r = new ProjectResponse();
        r.id = project.getId();
        r.name = project.getName();
        r.description = project.getDescription();
        r.ownerId = project.getOwner().getId();
        return r;
    }
}
