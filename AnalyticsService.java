package com.courseqa.service;

import com.courseqa.dto.AdminDashboardDto;
import com.courseqa.dto.DailyQueryCountDto;
import com.courseqa.dto.InstructorDashboardDto;
import com.courseqa.dto.InstructorInsightsDto;
import com.courseqa.dto.PageResponse;
import com.courseqa.dto.StudentDashboardDto;
import com.courseqa.dto.TopQuestionDto;
import com.courseqa.exception.BadRequestException;
import com.courseqa.model.Course;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.model.QueryHistory;
import com.courseqa.model.QueryOutcome;
import com.courseqa.model.User;
import com.courseqa.repository.CategoryRepository;
import com.courseqa.repository.CourseDocumentRepository;
import com.courseqa.repository.CourseRepository;
import com.courseqa.repository.FaqRepository;
import com.courseqa.repository.KnowledgeChunkRepository;
import com.courseqa.repository.QueryHistoryRepository;
import com.courseqa.repository.UserRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Aggregated dashboards and the administrator's query monitoring query.
 * Student query text is only shown to its owner or to administrators; the
 * instructor view groups questions anonymously for the instructor's courses.
 */
@Service
public class AnalyticsService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final FaqRepository faqRepository;
    private final QueryHistoryRepository queryHistoryRepository;
    private final QueryMapper queryMapper;
    private final DocumentService documentService;

    public AnalyticsService(UserRepository userRepository,
                            CategoryRepository categoryRepository,
                            CourseRepository courseRepository,
                            CourseDocumentRepository documentRepository,
                            KnowledgeChunkRepository chunkRepository,
                            FaqRepository faqRepository,
                            QueryHistoryRepository queryHistoryRepository,
                            QueryMapper queryMapper,
                            DocumentService documentService) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.faqRepository = faqRepository;
        this.queryHistoryRepository = queryHistoryRepository;
        this.queryMapper = queryMapper;
        this.documentService = documentService;
    }

    @Transactional(readOnly = true)
    public StudentDashboardDto studentDashboard(User student) {
        Page<QueryHistory> recent = queryHistoryRepository.findByStudentIdOrderByCreatedAtDesc(
                student.getId(), PageRequest.of(0, 5));
        return new StudentDashboardDto(
                queryHistoryRepository.countByStudentId(student.getId()),
                queryHistoryRepository.countByStudentIdAndOutcome(student.getId(), QueryOutcome.NO_RESULTS),
                courseRepository.count(),
                documentRepository.countByActiveTrueAndProcessingStatus(ProcessingStatus.PROCESSED),
                faqRepository.countByActiveTrue(),
                recent.getContent().stream().map(history -> queryMapper.summary(history, false)).toList()
        );
    }

    @Transactional(readOnly = true)
    public InstructorDashboardDto instructorDashboard(User instructor) {
        List<Course> courses = courseRepository.findByInstructorIdOrderByCodeAsc(instructor.getId());
        List<Long> courseIds = courses.stream().map(Course::getId).toList();
        var documents = documentRepository.findByCourseInstructorIdOrderByUploadedAtDesc(instructor.getId());
        var faqs = faqRepository.findByCourseInstructorIdOrderByUpdatedAtDesc(instructor.getId());

        long totalChunks = documents.stream().mapToLong(doc -> doc.getChunkCount()).sum();
        long processed = documents.stream()
                .filter(doc -> doc.getProcessingStatus() == ProcessingStatus.PROCESSED).count();
        long failed = documents.stream()
                .filter(doc -> doc.getProcessingStatus() == ProcessingStatus.FAILED).count();
        long totalQueries = courseIds.isEmpty() ? 0 : queryHistoryRepository.countByCourseIdIn(courseIds);

        return new InstructorDashboardDto(
                courses.size(),
                documents.size(),
                processed,
                failed,
                faqs.stream().filter(faq -> faq.isActive()).count(),
                totalChunks,
                totalQueries,
                documents.stream().limit(5).map(documentService::map).toList(),
                topQuestions(courseIds)
        );
    }

    @Transactional(readOnly = true)
    public InstructorInsightsDto instructorInsights(User instructor) {
        List<Long> courseIds = courseRepository.findByInstructorIdOrderByCodeAsc(instructor.getId()).stream()
                .map(Course::getId)
                .toList();
        if (courseIds.isEmpty()) {
            return new InstructorInsightsDto(0, 0, 0, List.of());
        }
        return new InstructorInsightsDto(
                queryHistoryRepository.countByCourseIdIn(courseIds),
                queryHistoryRepository.countByCourseIdInAndOutcome(courseIds, QueryOutcome.NO_RESULTS),
                queryHistoryRepository.countDistinctQuestionsByCourseIds(courseIds),
                topQuestions(courseIds)
        );
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto adminDashboard() {
        LocalDate today = LocalDate.now();
        Map<LocalDate, Long> daily = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            daily.put(today.minusDays(i), 0L);
        }
        for (Object[] row : queryHistoryRepository.countQueriesByDaySince(today.minusDays(6).atStartOfDay())) {
            LocalDate date = toLocalDate(row[0]);
            daily.put(date, ((Number) row[1]).longValue());
        }
        List<DailyQueryCountDto> byDay = daily.entrySet().stream()
                .map(entry -> new DailyQueryCountDto(
                        entry.getKey().format(DateTimeFormatter.ISO_LOCAL_DATE), entry.getValue()))
                .toList();

        List<com.courseqa.dto.QuerySummaryDto> recent = queryHistoryRepository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(history -> queryMapper.summary(history, true))
                .toList();

        return new AdminDashboardDto(
                userRepository.count(),
                userRepository.countByActiveTrue(),
                userRepository.countByRole_Name("STUDENT"),
                userRepository.countByRole_Name("INSTRUCTOR"),
                userRepository.countByRole_Name("ADMIN"),
                categoryRepository.count(),
                courseRepository.count(),
                documentRepository.count(),
                documentRepository.countByActiveTrueAndProcessingStatus(ProcessingStatus.PROCESSED),
                documentRepository.countByProcessingStatus(ProcessingStatus.FAILED),
                chunkRepository.count(),
                faqRepository.countByActiveTrue(),
                queryHistoryRepository.count(),
                queryHistoryRepository.countByCreatedAtGreaterThanEqual(today.atStartOfDay()),
                queryHistoryRepository.countByOutcome(QueryOutcome.NO_RESULTS),
                byDay,
                recent
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<com.courseqa.dto.QuerySummaryDto> adminQueries(String search, String outcomeText,
                                                                       Long courseId, int page, int size) {
        QueryOutcome outcome = parseOutcome(outcomeText);
        String searchTerm = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        Specification<QueryHistory> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (outcome != null) {
                predicates.add(cb.equal(root.get("outcome"), outcome));
            }
            if (courseId != null) {
                predicates.add(cb.equal(root.get("course").get("id"), courseId));
            }
            if (!searchTerm.isBlank()) {
                String pattern = "%" + searchTerm + "%";
                Join<QueryHistory, User> studentJoin = root.join("student", JoinType.INNER);
                Join<QueryHistory, Course> courseJoin = root.join("course", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("question")), pattern),
                        cb.like(cb.lower(studentJoin.get("fullName")), pattern),
                        cb.like(cb.lower(studentJoin.get("username")), pattern),
                        cb.like(cb.lower(courseJoin.get("code")), pattern),
                        cb.like(cb.lower(courseJoin.get("title")), pattern)
                ));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        PageRequest pageRequest = PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<QueryHistory> result = queryHistoryRepository.findAll(specification, pageRequest);
        return PageResponse.from(result, history -> queryMapper.summary(history, true));
    }

    public QueryOutcome parseOutcome(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return QueryOutcome.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown query outcome: " + value);
        }
    }

    private List<TopQuestionDto> topQuestions(List<Long> courseIds) {
        if (courseIds.isEmpty()) {
            return List.of();
        }
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        List<QueryHistory> entries = queryHistoryRepository
                .findByCourseIdInAndCreatedAtAfterOrderByCreatedAtDesc(courseIds, since);

        Map<String, QuestionAggregate> aggregates = new LinkedHashMap<>();
        for (QueryHistory entry : entries) {
            Long courseId = entry.getCourse() == null ? null : entry.getCourse().getId();
            String key = courseId + "|" + entry.getNormalizedQuery();
            QuestionAggregate aggregate = aggregates.computeIfAbsent(key, ignored -> new QuestionAggregate(
                    entry.getQuestion(),
                    entry.getCourse() == null ? null : entry.getCourse().getCode(),
                    entry.getCreatedAt()));
            aggregate.count++;
            if (entry.getOutcome() == QueryOutcome.NO_RESULTS) {
                aggregate.noResultCount++;
            }
            if (aggregate.lastAskedAt.isBefore(entry.getCreatedAt())) {
                aggregate.lastAskedAt = entry.getCreatedAt();
            }
        }

        return aggregates.values().stream()
                .sorted(Comparator.comparingLong((QuestionAggregate aggregate) -> aggregate.count).reversed()
                        .thenComparing(Comparator.comparing((QuestionAggregate aggregate) ->
                                aggregate.lastAskedAt).reversed())
                        .thenComparing(aggregate -> aggregate.question))
                .limit(10)
                .map(aggregate -> new TopQuestionDto(
                        aggregate.question,
                        aggregate.courseCode,
                        aggregate.count,
                        aggregate.noResultCount,
                        aggregate.lastAskedAt))
                .toList();
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date date) {
            return date.toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    private static class QuestionAggregate {
        private final String question;
        private final String courseCode;
        private long count = 0;
        private long noResultCount = 0;
        private LocalDateTime lastAskedAt;

        private QuestionAggregate(String question, String courseCode, LocalDateTime lastAskedAt) {
            this.question = question;
            this.courseCode = courseCode;
            this.lastAskedAt = lastAskedAt;
        }
    }
}
