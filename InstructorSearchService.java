package com.courseqa.service;

import com.courseqa.dto.InstructorSearchResponse;
import com.courseqa.dto.SearchRequest;
import com.courseqa.model.Course;
import com.courseqa.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Instructors can search the content of materials in their own courses. This
 * path deliberately has no student-history side effect.
 */
@Service
public class InstructorSearchService {

    private final RetrievalService retrievalService;
    private final CatalogService catalogService;

    public InstructorSearchService(RetrievalService retrievalService, CatalogService catalogService) {
        this.retrievalService = retrievalService;
        this.catalogService = catalogService;
    }

    @Transactional(readOnly = true)
    public InstructorSearchResponse search(User instructor, SearchRequest request) {
        Course course = null;
        if (request.courseId() != null) {
            course = catalogService.requireOwnedCourse(request.courseId(), instructor);
        }
        String question = request.question().trim();
        RetrievalResult retrieval = retrievalService.retrieve(question, request.courseId(), instructor.getId());
        return new InstructorSearchResponse(
                question,
                course == null ? null : course.getCode(),
                course == null ? null : course.getTitle(),
                StudentSearchService.outcomeOf(retrieval).name(),
                retrieval.faqMatch(),
                retrieval.passages()
        );
    }
}
