package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findAllByRole(Role role);

    List<User> findByUsernameIgnoreCaseIn(Collection<String> usernames);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = 'DEVELOPER'
              AND (
                  EXISTS (
                      SELECT p FROM Project p
                      WHERE p.id = :projectId
                        AND p.deleted = false
                        AND p.owner = u
                  )
                  OR EXISTS (
                      SELECT t FROM Ticket t
                      WHERE t.project.id = :projectId
                        AND t.project.deleted = false
                        AND t.deleted = false
                        AND t.assignee = u
                  )
              )
            ORDER BY (
                SELECT COUNT(t) FROM Ticket t
                WHERE t.assignee = u
                  AND t.project.id = :projectId
                  AND t.status != 'DONE'
                  AND t.deleted = false
                  AND t.project.deleted = false
            ) ASC, u.id ASC
            """)
    List<User> findLinkedDevelopersByProjectOrderedByWorkload(@Param("projectId") Long projectId);
}
