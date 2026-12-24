package com.courseqa.dto;

import java.time.LocalDateTime;

public record DocumentDto(
        Long id,
        String title,
        String originalFileName,
        String fileExtension,
        String contentType,
        long fileSize,
        Long courseId,
        String courseCode,
        String courseTitle,
        Long uploadedById,
        String uploadedByName,
        String processingStatus,
        String errorMessage,
        boolean active,
        Integer pageCount,
        int chunkCount,
        LocalDateTime uploadedAt,
        LocalDateTime processedAt
) {
}
