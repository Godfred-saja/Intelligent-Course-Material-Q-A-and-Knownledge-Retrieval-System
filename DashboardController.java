package com.courseqa.controller;

import com.courseqa.dto.AdminDashboardDto;
import com.courseqa.dto.InstructorDashboardDto;
import com.courseqa.dto.InstructorInsightsDto;
import com.courseqa.dto.PageResponse;
import com.courseqa.dto.QuerySummaryDto;
import com.courseqa.dto.StudentDashboardDto;
import com.courseqa.model.User;
import com.courseqa.service.AnalyticsService;
import com.courseqa.service.CurrentUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final AnalyticsService analyticsService;
    private final CurrentUserService currentUserService;

    public DashboardController(AnalyticsService analyticsService, CurrentUserService currentUserService) {
        this.analyticsService = analyticsService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/student/dashboard")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentDashboardDto studentDashboard(Authentication authentication) {
        User student = currentUserService.require(authentication);
        return analyticsService.studentDashboard(student);
    }

    @GetMapping("/instructor/dashboard")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public InstructorDashboardDto instructorDashboard(Authentication authentication) {
        User instructor = currentUserService.require(authentication);
        return analyticsService.instructorDashboard(instructor);
    }

    @GetMapping("/instructor/insights")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public InstructorInsightsDto instructorInsights(Authentication authentication) {
        User instructor = currentUserService.require(authentication);
        return analyticsService.instructorInsights(instructor);
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboardDto adminDashboard() {
        return analyticsService.adminDashboard();
    }

    @GetMapping("/admin/queries")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<QuerySummaryDto> adminQueries(@RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "10") int size,
                                                      @RequestParam(required = false) String outcome,
                                                      @RequestParam(required = false) Long courseId,
                                                      @RequestParam(required = false) String search) {
        return analyticsService.adminQueries(search, outcome, courseId, page, size);
    }
}
