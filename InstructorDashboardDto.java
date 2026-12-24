package com.courseqa.dto;

import java.util.List;

public record InstructorDashboardDto(
        long courses,
        long totalDocuments,
        long processedDocuments,
        long failedDocuments,
        long activeFaqs,
        long totalChunks,
        long totalQueries,
        List<DocumentDto> recentDocuments,
        List<TopQuestionDto> topQuestions
) {
}
