package com.courseqa.dto;

import java.time.LocalDateTime;

public record FaqDto(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        String question,
        String answer,
        String keywords,
        boolean active,
        String createdByName,
        LocalDateTime updatedAt
) {
}
