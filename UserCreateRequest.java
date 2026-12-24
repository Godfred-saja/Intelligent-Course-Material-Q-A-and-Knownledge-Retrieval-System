package com.courseqa.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "Username is required.")
        @Size(min = 3, max = 60, message = "Username must be 3–60 characters.")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Username may contain letters, numbers, dots, dashes and underscores.")
        String username,

        @NotBlank(message = "Full name is required.")
        @Size(max = 120, message = "Full name is too long.")
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 160, message = "Email is too long.")
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 100, message = "Password must be 8–100 characters.")
        String password,

        @NotBlank(message = "Role is required.")
        String roleName,

        @NotNull(message = "Active status is required.")
        Boolean active
) {
}
