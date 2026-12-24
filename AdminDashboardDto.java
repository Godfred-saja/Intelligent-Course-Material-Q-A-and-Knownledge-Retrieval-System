package com.courseqa.dto;

import java.util.List;

public record AdminDashboardDto(
        long totalUsers,
        long activeUsers,
        long students,
        long instructors,
        long admins,
        long categories,
        long courses,
        long totalDocuments,
        long activeDocuments,
        long failedDocuments,
        long totalChunks,
        long activeFaqs,
        long totalQueries,
        long queriesToday,
        long noResultQueries,
        List<DailyQueryCountDto> queriesByDay,
        List<QuerySummaryDto> recentQueries
) {
}
