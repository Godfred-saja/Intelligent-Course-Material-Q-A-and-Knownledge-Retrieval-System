package com.courseqa.dto;

import java.util.List;

public record StudentDashboardDto(
        long totalQueries,
        long noResultQueries,
        long availableCourses,
        long activeMaterials,
        long activeFaqs,
        List<QuerySummaryDto> recentQueries
) {
}
