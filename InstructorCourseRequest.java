package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InstructorCourseRequest(
        @NotBlank(message = "Course title is required.")
        @Size(max = 160, message = "Course title is too long.")
        String title,

        @Size(max = 5000, message = "Description is too long.")
        String description
) {
}
