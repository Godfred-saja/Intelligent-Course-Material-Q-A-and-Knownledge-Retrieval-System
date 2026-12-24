package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FaqRequest(
        @NotNull(message = "Course is required.")
        Long courseId,

        @NotBlank(message = "Question is required.")
        @Size(min = 5, max = 500, message = "Question must be 5–500 characters.")
        String question,

        @NotBlank(message = "Answer is required.")
        @Size(min = 5, max = 10000, message = "Answer must be 5–10,000 characters.")
        String answer,

        @Size(max = 500, message = "Keywords must be at most 500 characters.")
        String keywords,

        Boolean active
) {
}
