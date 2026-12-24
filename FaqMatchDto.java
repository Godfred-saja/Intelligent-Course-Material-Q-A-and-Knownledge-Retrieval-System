package com.courseqa.dto;

import java.util.List;

public record FaqMatchDto(
        Long id,
        String question,
        String answer,
        Long courseId,
        String courseCode,
        String courseTitle,
        int relevancePercent,
        List<String> matchedTerms
) {
}
