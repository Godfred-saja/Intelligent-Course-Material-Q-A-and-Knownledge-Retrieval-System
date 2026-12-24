package com.courseqa.service;

import com.courseqa.dto.FaqMatchDto;
import com.courseqa.dto.PassageDto;
import com.courseqa.dto.QueryDetailDto;
import com.courseqa.dto.QuerySummaryDto;
import com.courseqa.model.Faq;
import com.courseqa.model.QueryHistory;
import com.courseqa.model.QueryResult;
import com.courseqa.repository.QueryResultRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts persisted query rows into the API's history/result representation.
 * Keeping this in one place stops the student and admin views from drifting.
 */
@Component
public class QueryMapper {

    private final QueryResultRepository queryResultRepository;

    public QueryMapper(QueryResultRepository queryResultRepository) {
        this.queryResultRepository = queryResultRepository;
    }

    public QuerySummaryDto summary(QueryHistory history, boolean includeStudent) {
        return new QuerySummaryDto(
                history.getId(),
                history.getQuestion(),
                history.getCreatedAt(),
                history.getOutcome().name(),
                history.getResultCount(),
                history.getDurationMs(),
                history.getFaq() != null,
                history.getFaq() == null ? null : history.getFaq().getQuestion(),
                history.getCourse() == null ? null : history.getCourse().getCode(),
                history.getCourse() == null ? null : history.getCourse().getTitle(),
                includeStudent ? history.getStudent().getFullName() : null,
                includeStudent ? history.getStudent().getUsername() : null
        );
    }

    public QueryDetailDto detail(QueryHistory history) {
        List<PassageDto> passages = new ArrayList<>();
        for (QueryResult result : queryResultRepository.findByQueryIdOrderByRankOrderAsc(history.getId())) {
            passages.add(new PassageDto(
                    result.getId(),
                    result.getChunk() == null ? null : result.getChunk().getId(),
                    result.getDocument() == null ? null : result.getDocument().getId(),
                    result.getDocumentTitle(),
                    result.getFileName(),
                    history.getCourse() == null ? null : history.getCourse().getId(),
                    result.getCourseCode(),
                    result.getCourseTitle(),
                    result.getPageNumber(),
                    result.getChunkIndex(),
                    result.getSnippet(),
                    parseTerms(result.getMatchedTerms()),
                    result.getRelevanceScore(),
                    result.getRelevancePercent(),
                    RetrievalService.relevanceLabel(result.getRelevancePercent()),
                    result.getRankOrder()
            ));
        }

        return new QueryDetailDto(
                history.getId(),
                history.getQuestion(),
                history.getCreatedAt(),
                history.getOutcome().name(),
                history.getResultCount(),
                history.getDurationMs(),
                history.getCourse() == null ? null : history.getCourse().getCode(),
                history.getCourse() == null ? null : history.getCourse().getTitle(),
                faqMatch(history),
                passages
        );
    }

    public FaqMatchDto faqMatch(QueryHistory history) {
        Faq faq = history.getFaq();
        if (faq == null) {
            return null;
        }
        int percent = history.getFaqRelevancePercent() == null ? 100 : history.getFaqRelevancePercent();
        return new FaqMatchDto(
                faq.getId(),
                faq.getQuestion(),
                faq.getAnswer(),
                faq.getCourse().getId(),
                faq.getCourse().getCode(),
                faq.getCourse().getTitle(),
                percent,
                parseTerms(history.getFaqMatchedTerms())
        );
    }

    public static String joinTerms(List<String> terms) {
        if (terms == null || terms.isEmpty()) {
            return null;
        }
        return String.join(",", terms);
    }

    public static List<String> parseTerms(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        List<String> terms = new ArrayList<>();
        for (String term : value.split(",")) {
            if (!term.isBlank()) {
                terms.add(term.trim());
            }
        }
        return terms;
    }
}
