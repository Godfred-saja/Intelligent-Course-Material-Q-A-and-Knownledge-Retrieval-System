package com.courseqa.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "Full name is required.")
        @Size(max = 120, message = "Full name is too long.")
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 160, message = "Email is too long.")
        String email,

        @NotBlank(message = "Role is required.")
        String roleName,

        @NotNull(message = "Active status is required.")
        Boolean active,

        @Size(min = 8, max = 100, message = "Password must be 8–100 characters.")
        String password
) {
}
