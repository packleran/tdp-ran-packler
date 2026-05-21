package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.CreateProjectRequest;
import com.att.tdp.issueflow.dto.request.UpdateProjectRequest;
import com.att.tdp.issueflow.dto.response.ProjectResponse;
import com.att.tdp.issueflow.dto.response.WorkloadResponse;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.ProjectRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAllByDeletedFalse().stream().map(ProjectResponse::from).toList();
    }

    public ProjectResponse getProjectById(Long id) {
        return ProjectResponse.from(findActiveById(id));
    }

    @Transactional
    public ProjectResponse createProject(CreateProjectRequest req, Long actorId) {
        User owner = userRepository.findById(req.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.getOwnerId()));
        Project project = new Project();
        project.setName(req.getName());
        project.setDescription(req.getDescription());
        project.setOwner(owner);
        project = projectRepository.save(project);
        auditLogService.logProject("CREATE", project.getId(), actorId);
        return ProjectResponse.from(project);
    }

    @Transactional
    public ProjectResponse updateProject(Long id, UpdateProjectRequest req, Long actorId) {
        Project project = findActiveById(id);
        if (req.getName() != null) project.setName(req.getName());
        if (req.getDescription() != null) project.setDescription(req.getDescription());
        project = projectRepository.save(project);
        auditLogService.logProject("UPDATE", id, actorId);
        return ProjectResponse.from(project);
    }

    @Transactional
    public void softDeleteProject(Long id, Long actorId) {
        Project project = findActiveById(id);
        project.setDeleted(true);
        project.setDeletedAt(LocalDateTime.now());
        projectRepository.save(project);
        auditLogService.logProject("DELETE", id, actorId);
    }

    public List<ProjectResponse> getDeletedProjects() {
        return projectRepository.findAllByDeletedTrue().stream().map(ProjectResponse::from).toList();
    }

    @Transactional
    public ProjectResponse restoreProject(Long id, Long actorId) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
        if (!project.isDeleted()) {
            throw new BusinessRuleException("Project is not deleted");
        }
        project.setDeleted(false);
        project.setDeletedAt(null);
        project = projectRepository.save(project);
        auditLogService.logProject("RESTORE", id, actorId);
        return ProjectResponse.from(project);
    }

    public List<WorkloadResponse> getWorkload(Long projectId) {
        findActiveById(projectId);
        List<User> developers = userRepository.findLinkedDevelopersByProjectOrderedByWorkload(projectId);
        Map<Long, Long> countsByDev = ticketRepository.countOpenTicketsByProject(projectId)
                .stream().collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
        return developers.stream()
                .map(dev -> new WorkloadResponse(dev.getId(), dev.getUsername(),
                        countsByDev.getOrDefault(dev.getId(), 0L)))
                .toList();
    }

    public Project findActiveById(Long id) {
        return projectRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }
}
