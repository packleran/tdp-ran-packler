package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findAllByDeletedFalse();
    List<Project> findAllByDeletedTrue();
    Optional<Project> findByIdAndDeletedFalse(Long id);
}
