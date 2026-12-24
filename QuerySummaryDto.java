package com.courseqa.dto;

import java.time.LocalDateTime;

public record QuerySummaryDto(
        Long id,
        String question,
        LocalDateTime createdAt,
        String outcome,
        int resultCount,
        long durationMs,
        boolean faqMatched,
        String faqQuestion,
        String courseCode,
        String courseTitle,
        String studentName,
        String studentUsername
) {
}
