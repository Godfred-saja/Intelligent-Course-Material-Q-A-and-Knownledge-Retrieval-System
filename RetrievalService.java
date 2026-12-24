package com.courseqa.service;

import com.courseqa.dto.FaqMatchDto;
import com.courseqa.dto.PassageDto;
import com.courseqa.model.Faq;
import com.courseqa.model.KnowledgeChunk;
import com.courseqa.repository.ChunkCandidateRepository;
import com.courseqa.repository.FaqRepository;
import com.courseqa.repository.KnowledgeChunkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds candidates in MySQL, then ranks them with an explainable TF-IDF-style
 * score. FAQs are matched first because curated answers take priority, but
 * supporting passages are still returned.
 */
@Service
public class RetrievalService {

    private final ChunkCandidateRepository candidateRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final FaqRepository faqRepository;
    private final FaqMatchingService faqMatchingService;
    private final int maxResults;
    private final int candidateLimit;
    private final double faqThreshold;

    public RetrievalService(ChunkCandidateRepository candidateRepository,
                            KnowledgeChunkRepository chunkRepository,
                            FaqRepository faqRepository,
                            FaqMatchingService faqMatchingService,
                            @Value("${app.retrieval.max-results:8}") int maxResults,
                            @Value("${app.retrieval.candidate-limit:150}") int candidateLimit,
                            @Value("${app.retrieval.faq-threshold:0.6}") double faqThreshold) {
        this.candidateRepository = candidateRepository;
        this.chunkRepository = chunkRepository;
        this.faqRepository = faqRepository;
        this.faqMatchingService = faqMatchingService;
        this.maxResults = maxResults;
        this.candidateLimit = candidateLimit;
        this.faqThreshold = faqThreshold;
    }

    @Transactional(readOnly = true)
    public RetrievalResult retrieve(String question, Long courseId, Long instructorId) {
        List<String> queryTokens = TextNormalizer.uniqueMeaningfulTokens(question);
        if (queryTokens.isEmpty()) {
            return new RetrievalResult(null, List.of());
        }

        String normalizedQuestion = TextNormalizer.normalize(question);

        List<Faq> faqs = faqRepository.findByActiveTrueOrderByUpdatedAtDesc().stream()
                .filter(faq -> courseId == null || faq.getCourse().getId().equals(courseId))
                .filter(faq -> instructorId == null
                        || faq.getCourse().getInstructor().getId().equals(instructorId))
                .toList();
        FaqMatchResult faqMatch = faqMatchingService.findBestMatch(
                faqs, normalizedQuestion, queryTokens, faqThreshold);

        String fullTextQuery = String.join(" ", queryTokens);
        List<Long> candidateIds = candidateRepository.findFullTextCandidateIds(
                fullTextQuery, courseId, instructorId, candidateLimit);
        if (candidateIds.isEmpty()) {
            candidateIds = candidateRepository.findLikeCandidateIds(
                    expandedLikeTokens(queryTokens), courseId, instructorId, candidateLimit);
        }

        List<PassageDto> passages = List.of();
        if (!candidateIds.isEmpty()) {
            List<KnowledgeChunk> chunks = chunkRepository.findAllWithSourcesByIds(candidateIds);
            double minimumCoverage = faqMatch != null ? 0.75 : 0.5;
            passages = rank(chunks, queryTokens, normalizedQuestion, minimumCoverage);
        }

        FaqMatchDto faqDto = null;
        if (faqMatch != null) {
            Faq faq = faqMatch.faq();
            faqDto = new FaqMatchDto(
                    faq.getId(),
                    faq.getQuestion(),
                    faq.getAnswer(),
                    faq.getCourse().getId(),
                    faq.getCourse().getCode(),
                    faq.getCourse().getTitle(),
                    (int) Math.round(faqMatch.score() * 100),
                    faqMatch.matchedTerms()
            );
        }
        return new RetrievalResult(faqDto, passages);
    }

    private List<String> expandedLikeTokens(List<String> queryTokens) {
        Set<String> expanded = new LinkedHashSet<>();
        for (String token : queryTokens) {
            expanded.add(token);
            expanded.add(TextNormalizer.stem(token));
        }
        return new ArrayList<>(expanded);
    }

    private List<PassageDto> rank(List<KnowledgeChunk> chunks, List<String> queryTokens,
                                  String normalizedQuestion, double minimumCoverage) {
        List<Candidate> candidates = new ArrayList<>();
        String phrase = String.join(" ", queryTokens);

        for (KnowledgeChunk chunk : chunks) {
            List<String> contentTokens = TextNormalizer.allTokens(chunk.getContent());
            if (contentTokens.isEmpty()) {
                continue;
            }

            Map<String, Integer> rawCounts = new HashMap<>();
            for (String token : contentTokens) {
                rawCounts.merge(token, 1, Integer::sum);
            }

            Set<String> tokenKeys = new LinkedHashSet<>();
            for (String token : rawCounts.keySet()) {
                tokenKeys.addAll(TextNormalizer.variantKeys(token));
            }

            Map<String, Integer> termFrequencies = new HashMap<>();
            Set<String> matched = new LinkedHashSet<>();
            for (String queryToken : queryTokens) {
                int tf = 0;
                for (Map.Entry<String, Integer> entry : rawCounts.entrySet()) {
                    if (TextNormalizer.termsMatch(entry.getKey(), queryToken)) {
                        tf += entry.getValue();
                    }
                }
                if (tf > 0) {
                    termFrequencies.put(queryToken, tf);
                    matched.add(queryToken);
                }
            }
            if (matched.isEmpty()) {
                continue;
            }

            Candidate candidate = new Candidate();
            candidate.chunk = chunk;
            candidate.tokenKeys = tokenKeys;
            candidate.termFrequencies = termFrequencies;
            candidate.matchedTerms = matched;
            candidate.coverage = (double) matched.size() / queryTokens.size();
            if (candidate.coverage < minimumCoverage) {
                continue;
            }
            candidate.phraseBonus = queryTokens.size() >= 2
                    && TextNormalizer.normalize(chunk.getContent()).contains(phrase) ? 1.0 : 0.0;
            candidate.titleBonus = titleBonus(chunk, queryTokens);
            candidates.add(candidate);
        }

        if (candidates.isEmpty()) {
            return List.of();
        }

        int documentCount = candidates.size();
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (String queryToken : queryTokens) {
            int df = 0;
            for (Candidate candidate : candidates) {
                if (candidate.matchedTerms.contains(queryToken)) {
                    df++;
                }
            }
            documentFrequency.put(queryToken, df);
        }

        double maxTfidf = 0.0;
        for (Candidate candidate : candidates) {
            double rawTfidf = 0.0;
            for (Map.Entry<String, Integer> entry : candidate.termFrequencies.entrySet()) {
                int df = documentFrequency.getOrDefault(entry.getKey(), 0);
                double idf = Math.log(1.0 + (documentCount - df + 0.5) / (df + 0.5));
                double tf = 1.0 + Math.log(1.0 + entry.getValue());
                rawTfidf += tf * idf;
            }
            candidate.rawTfidf = rawTfidf;
            maxTfidf = Math.max(maxTfidf, rawTfidf);
        }

        for (Candidate candidate : candidates) {
            double normalizedTfidf = maxTfidf > 0.0 ? candidate.rawTfidf / maxTfidf : 0.0;
            candidate.finalScore = 6.0 * candidate.coverage
                    + 0.6 * normalizedTfidf
                    + 1.2 * candidate.phraseBonus
                    + 0.7 * candidate.titleBonus;
        }

        candidates.sort(Comparator.comparingDouble(Candidate::finalScore).reversed()
                .thenComparing(Comparator.comparingDouble(Candidate::coverage).reversed())
                .thenComparing(candidate -> candidate.chunk.getId()));

        List<PassageDto> result = new ArrayList<>();
        int rank = 1;
        for (Candidate candidate : candidates) {
            if (result.size() >= maxResults) {
                break;
            }
            List<String> matchedTerms = new ArrayList<>();
            for (String queryToken : queryTokens) {
                if (candidate.matchedTerms.contains(queryToken)) {
                    matchedTerms.add(queryToken);
                }
            }
            KnowledgeChunk chunk = candidate.chunk;
            int relevancePercent = (int) Math.round(candidate.coverage * 100.0);
            result.add(new PassageDto(
                    null,
                    chunk.getId(),
                    chunk.getDocument().getId(),
                    chunk.getDocument().getTitle(),
                    chunk.getDocument().getOriginalFileName(),
                    chunk.getDocument().getCourse().getId(),
                    chunk.getDocument().getCourse().getCode(),
                    chunk.getDocument().getCourse().getTitle(),
                    chunk.getPageNumber(),
                    chunk.getChunkIndex(),
                    makeSnippet(chunk.getContent(), matchedTerms),
                    matchedTerms,
                    candidate.finalScore,
                    relevancePercent,
                    relevanceLabel(relevancePercent),
                    rank++
            ));
        }
        return result;
    }

    private double titleBonus(KnowledgeChunk chunk, List<String> queryTokens) {
        String haystack = chunk.getDocument().getTitle() + " " + chunk.getDocument().getOriginalFileName()
                + " " + chunk.getDocument().getCourse().getCode() + " "
                + chunk.getDocument().getCourse().getTitle();
        Set<String> titleKeys = new LinkedHashSet<>();
        for (String token : TextNormalizer.allTokens(haystack)) {
            titleKeys.addAll(TextNormalizer.variantKeys(token));
        }
        int matchedInTitle = 0;
        for (String queryToken : queryTokens) {
            if (TextNormalizer.sharesTerm(titleKeys, queryToken)) {
                matchedInTitle++;
            }
        }
        return (double) matchedInTitle / queryTokens.size();
    }

    private String makeSnippet(String content, List<String> matchedTerms) {
        if (content == null) {
            return "";
        }
        int maxLength = 420;
        if (content.length() <= maxLength) {
            return content;
        }

        String lower = content.toLowerCase(Locale.ROOT);
        int firstMatch = Integer.MAX_VALUE;
        for (String term : matchedTerms) {
            int index = lower.indexOf(term.toLowerCase(Locale.ROOT));
            if (index >= 0 && index < firstMatch) {
                firstMatch = index;
            }
            int stem = lower.indexOf(TextNormalizer.stem(term.toLowerCase(Locale.ROOT)));
            if (stem >= 0 && stem < firstMatch) {
                firstMatch = stem;
            }
        }
        if (firstMatch == Integer.MAX_VALUE) {
            firstMatch = 0;
        }

        int start = Math.max(0, firstMatch - 120);
        if (start > 0) {
            int nextSpace = content.indexOf(' ', start);
            if (nextSpace >= 0 && nextSpace < firstMatch) {
                start = nextSpace + 1;
            }
        }
        int end = Math.min(content.length(), start + maxLength);
        if (end < content.length()) {
            int previousSpace = content.lastIndexOf(' ', end);
            if (previousSpace > start) {
                end = previousSpace;
            }
        }
        return (start > 0 ? "… " : "") + content.substring(start, end).trim()
                + (end < content.length() ? " …" : "");
    }

    public static String relevanceLabel(int percent) {
        if (percent >= 75) {
            return "strong";
        }
        if (percent >= 50) {
            return "good";
        }
        return "partial";
    }

    private static class Candidate {
        private KnowledgeChunk chunk;
        private Set<String> tokenKeys;
        private Map<String, Integer> termFrequencies;
        private Set<String> matchedTerms;
        private double coverage;
        private double rawTfidf;
        private double phraseBonus;
        private double titleBonus;
        private double finalScore;

        double finalScore() {
            return finalScore;
        }

        double coverage() {
            return coverage;
        }
    }
}
