package com.courseqa.service;

import java.util.List;

public record ExtractedDocument(List<ExtractedPage> pages, Integer pageCount) {
}
