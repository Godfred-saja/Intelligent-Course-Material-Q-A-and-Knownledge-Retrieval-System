package com.courseqa.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A private record of one student search. Results are snapshotted in
 * QueryResult rows so that history remains readable.
 */
@Entity
@Table(name = "query_history")
public class QueryHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "faq_id")
    private Faq faq;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(name = "normalized_query", nullable = false, length = 1000)
    private String normalizedQuery;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QueryOutcome outcome;

    @Column(name = "result_count", nullable = false)
    private int resultCount;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "faq_relevance_percent")
    private Integer faqRelevancePercent;

    @Column(name = "faq_matched_terms", length = 500)
    private String faqMatchedTerms;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public Faq getFaq() {
        return faq;
    }

    public void setFaq(Faq faq) {
        this.faq = faq;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getNormalizedQuery() {
        return normalizedQuery;
    }

    public void setNormalizedQuery(String normalizedQuery) {
        this.normalizedQuery = normalizedQuery;
    }

    public QueryOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(QueryOutcome outcome) {
        this.outcome = outcome;
    }

    public int getResultCount() {
        return resultCount;
    }

    public void setResultCount(int resultCount) {
        this.resultCount = resultCount;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public Integer getFaqRelevancePercent() {
        return faqRelevancePercent;
    }

    public void setFaqRelevancePercent(Integer faqRelevancePercent) {
        this.faqRelevancePercent = faqRelevancePercent;
    }

    public String getFaqMatchedTerms() {
        return faqMatchedTerms;
    }

    public void setFaqMatchedTerms(String faqMatchedTerms) {
        this.faqMatchedTerms = faqMatchedTerms;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
