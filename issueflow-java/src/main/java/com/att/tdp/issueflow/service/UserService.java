package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.request.CreateUserRequest;
import com.att.tdp.issueflow.dto.request.UpdateUserRequest;
import com.att.tdp.issueflow.dto.response.UserResponse;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.exception.BusinessRuleException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    public UserResponse getUserById(Long id) {
        return UserResponse.from(findById(id));
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req, Long actorId) {
        if (userRepository.existsByUsernameIgnoreCase(req.getUsername())) {
            throw new BusinessRuleException("Username '" + req.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(req.getEmail())) {
            throw new BusinessRuleException("Email '" + req.getEmail() + "' is already registered");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setEmail(req.getEmail());
        user.setFullName(req.getFullName());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user = userRepository.save(user);
        auditLogService.logUser("CREATE", user.getId(), actorId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest req, Long actorId) {
        User user = findById(id);
        if (req.getFullName() != null) user.setFullName(req.getFullName());
        if (req.getRole() != null) user.setRole(req.getRole());
        user = userRepository.save(user);
        auditLogService.logUser("UPDATE", id, actorId);
        return UserResponse.from(user);
    }

    @Transactional
    public void deleteUser(Long id, Long actorId) {
        findById(id);
        userRepository.deleteById(id);
        auditLogService.logUser("DELETE", id, actorId);
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
