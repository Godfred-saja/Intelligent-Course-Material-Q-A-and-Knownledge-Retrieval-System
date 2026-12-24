package com.courseqa.controller;

import com.courseqa.dto.InstructorSearchResponse;
import com.courseqa.dto.SearchRequest;
import com.courseqa.model.User;
import com.courseqa.service.CurrentUserService;
import com.courseqa.service.InstructorSearchService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/instructor/search")
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorSearchController {

    private final InstructorSearchService searchService;
    private final CurrentUserService currentUserService;

    public InstructorSearchController(InstructorSearchService searchService,
                                      CurrentUserService currentUserService) {
        this.searchService = searchService;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    public InstructorSearchResponse search(@Valid @RequestBody SearchRequest request,
                                           Authentication authentication) {
        User instructor = currentUserService.require(authentication);
        return searchService.search(instructor, request);
    }
}
