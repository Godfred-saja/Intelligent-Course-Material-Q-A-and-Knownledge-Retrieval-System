package com.courseqa.dto;

import jakarta.validation.constraints.NotNull;

public record FaqStatusRequest(
        @NotNull(message = "Active status is required.")
        Boolean active
) {
}
