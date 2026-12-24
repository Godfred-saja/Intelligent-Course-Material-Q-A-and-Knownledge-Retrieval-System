package com.courseqa.dto;

import java.time.LocalDateTime;
import java.util.List;

public record QueryDetailDto(
        Long id,
        String question,
        LocalDateTime createdAt,
        String outcome,
        int resultCount,
        long durationMs,
        String courseCode,
        String courseTitle,
        FaqMatchDto faqMatch,
        List<PassageDto> passages
) {
}
