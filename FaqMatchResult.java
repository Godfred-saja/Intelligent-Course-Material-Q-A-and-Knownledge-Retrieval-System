package com.courseqa.service;

import com.courseqa.model.Faq;

import java.util.List;

public record FaqMatchResult(Faq faq, double score, List<String> matchedTerms) {
}
