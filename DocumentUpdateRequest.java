package com.courseqa.dto;

import jakarta.validation.constraints.Size;

public record DocumentUpdateRequest(
        @Size(min = 1, max = 200, message = "Title must be 1–200 characters.")
        String title,

        Boolean active
) {
}
