package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CourseRequest(
        @NotBlank(message = "Course code is required.")
        @Size(max = 20, message = "Course code is too long.")
        String code,

        @NotBlank(message = "Course title is required.")
        @Size(max = 160, message = "Course title is too long.")
        String title,

        @Size(max = 5000, message = "Description is too long.")
        String description,

        @NotNull(message = "Category is required.")
        Long categoryId,

        @NotNull(message = "Instructor is required.")
        Long instructorId
) {
}
