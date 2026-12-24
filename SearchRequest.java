package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(
        @NotBlank(message = "Please enter a question or keywords.")
        @Size(min = 2, max = 1000, message = "Question must be 2–1000 characters.")
        String question,

        Long courseId
) {
}
