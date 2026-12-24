package com.courseqa.dto;

import java.util.List;

public record InstructorSearchResponse(
        String question,
        String courseCode,
        String courseTitle,
        String outcome,
        FaqMatchDto faqMatch,
        List<PassageDto> passages
) {
}
