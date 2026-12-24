package com.courseqa.service;

import com.courseqa.dto.FaqMatchDto;
import com.courseqa.dto.PassageDto;

import java.util.List;

public record RetrievalResult(FaqMatchDto faqMatch, List<PassageDto> passages) {
}
