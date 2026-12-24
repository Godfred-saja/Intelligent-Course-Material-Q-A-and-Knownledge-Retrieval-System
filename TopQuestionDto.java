package com.courseqa.dto;

import java.time.LocalDateTime;

public record TopQuestionDto(
        String question,
        String courseCode,
        long count,
        long noResultCount,
        LocalDateTime lastAskedAt
) {
}
