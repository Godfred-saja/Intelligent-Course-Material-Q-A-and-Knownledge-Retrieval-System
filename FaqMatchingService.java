package com.courseqa.service;

import com.courseqa.model.Faq;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Chooses a curated FAQ when the query substantially overlaps its question or
 * curated keywords. A single-word query is only matched when that word is one
 * of the FAQ's keywords, preventing generic words from hijacking a search.
 */
@Service
public class FaqMatchingService {

    public FaqMatchResult findBestMatch(List<Faq> faqs, String normalizedQuestion,
                                        List<String> queryTokens, double threshold) {
        if (faqs == null || faqs.isEmpty() || queryTokens.isEmpty()) {
            return null;
        }

        Faq bestFaq = null;
        double bestScore = 0.0;
        List<String> bestTerms = List.of();

        for (Faq faq : faqs) {
            Set<String> questionKeys = tokenKeySet(faq.getQuestion());
            Set<String> keywordKeys = tokenKeySet(faq.getKeywords());

            List<String> matched = new ArrayList<>();
            for (String queryToken : queryTokens) {
                if (TextNormalizer.sharesTerm(questionKeys, queryToken)
                        || TextNormalizer.sharesTerm(keywordKeys, queryToken)) {
                    matched.add(queryToken);
                }
            }

            boolean exactQuestion = normalizedQuestion.equals(TextNormalizer.normalize(faq.getQuestion()));
            double coverage = (double) matched.size() / queryTokens.size();

            double score;
            if (exactQuestion) {
                score = 1.0;
            } else if (queryTokens.size() == 1) {
                boolean keywordHit = faq.getKeywords() != null
                        && !faq.getKeywords().isBlank()
                        && TextNormalizer.sharesTerm(keywordKeys, queryTokens.get(0));
                score = keywordHit ? 1.0 : 0.0;
            } else {
                score = coverage;
            }

            if (score >= threshold && score > bestScore) {
                bestFaq = faq;
                bestScore = score;
                bestTerms = matched;
            }
        }

        if (bestFaq == null) {
            return null;
        }
        return new FaqMatchResult(bestFaq, bestScore, bestTerms);
    }

    private Set<String> tokenKeySet(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return TextNormalizer.allTokens(text).stream()
                .flatMap(token -> TextNormalizer.variantKeys(token).stream())
                .collect(java.util.stream.Collectors.toSet());
    }
}
