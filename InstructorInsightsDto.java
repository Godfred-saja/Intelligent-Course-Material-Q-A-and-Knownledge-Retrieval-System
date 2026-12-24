package com.courseqa.dto;

import java.util.List;

public record InstructorInsightsDto(
        long totalQueries,
        long noResultQueries,
        long uniqueQuestions,
        List<TopQuestionDto> topQuestions
) {
}
