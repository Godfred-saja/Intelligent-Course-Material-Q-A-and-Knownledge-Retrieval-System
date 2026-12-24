package com.courseqa.dto;

public record CourseDto(
        Long id,
        String code,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        Long instructorId,
        String instructorName,
        long documentCount,
        long activeDocumentCount,
        long faqCount,
        long activeFaqCount
) {
}
