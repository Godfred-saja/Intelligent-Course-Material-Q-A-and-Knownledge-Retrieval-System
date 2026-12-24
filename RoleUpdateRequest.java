package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(
        @NotBlank(message = "Display name is required.")
        @Size(max = 80, message = "Display name is too long.")
        String displayName,

        @NotBlank(message = "Description is required.")
        @Size(max = 255, message = "Description is too long.")
        String description
) {
}
