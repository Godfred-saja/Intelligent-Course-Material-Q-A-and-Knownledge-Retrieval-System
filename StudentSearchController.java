package com.courseqa.controller;

import com.courseqa.dto.PageResponse;
import com.courseqa.dto.QueryDetailDto;
import com.courseqa.dto.QuerySummaryDto;
import com.courseqa.dto.SearchRequest;
import com.courseqa.model.User;
import com.courseqa.service.CurrentUserService;
import com.courseqa.service.StudentSearchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentSearchController {

    private final StudentSearchService studentSearchService;
    private final CurrentUserService currentUserService;

    public StudentSearchController(StudentSearchService studentSearchService,
                                   CurrentUserService currentUserService) {
        this.studentSearchService = studentSearchService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/search")
    public QueryDetailDto search(@Valid @RequestBody SearchRequest request, Authentication authentication) {
        User student = currentUserService.require(authentication);
        return studentSearchService.search(student, request);
    }

    @GetMapping("/queries")
    public PageResponse<QuerySummaryDto> history(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 Authentication authentication) {
        User student = currentUserService.require(authentication);
        return studentSearchService.history(student, page, size);
    }

    @GetMapping("/queries/{id}")
    public QueryDetailDto getQuery(@PathVariable Long id, Authentication authentication) {
        User student = currentUserService.require(authentication);
        return studentSearchService.getDetail(id, student);
    }

    @DeleteMapping("/queries/{id}")
    public ResponseEntity<Void> deleteQuery(@PathVariable Long id, Authentication authentication) {
        User student = currentUserService.require(authentication);
        studentSearchService.deleteHistory(id, student);
        return ResponseEntity.noContent().build();
    }
}
