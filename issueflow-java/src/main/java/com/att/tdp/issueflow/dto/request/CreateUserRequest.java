package com.att.tdp.issueflow.dto.request;

import com.att.tdp.issueflow.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CreateUserRequest {
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "must contain only letters, numbers, and underscores")
    private String username;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String fullName;

    @NotBlank
    private String password;

    @NotNull
    private Role role;
}
