package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required.")
        @Size(max = 80, message = "Category name is too long.")
        String name,

        @Size(max = 255, message = "Description is too long.")
        String description
) {
}
