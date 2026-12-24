package com.courseqa.dto;

import java.util.List;

/**
 * One cited passage returned by a search or reopened from history.
 */
public record PassageDto(
        Long id,
        Long chunkId,
        Long documentId,
        String documentTitle,
        String fileName,
        Long courseId,
        String courseCode,
        String courseTitle,
        Integer pageNumber,
        int chunkIndex,
        String snippet,
        List<String> matchedTerms,
        double relevanceScore,
        int relevancePercent,
        String relevanceLabel,
        int rank
) {
}
