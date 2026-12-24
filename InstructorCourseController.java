package com.courseqa.controller;

import com.courseqa.dto.CourseDto;
import com.courseqa.dto.InstructorCourseRequest;
import com.courseqa.model.User;
import com.courseqa.service.CatalogService;
import com.courseqa.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/instructor/courses")
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorCourseController {

    private final CatalogService catalogService;
    private final CurrentUserService currentUserService;

    public InstructorCourseController(CatalogService catalogService, CurrentUserService currentUserService) {
        this.catalogService = catalogService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<CourseDto> myCourses(Authentication authentication) {
        User instructor = currentUserService.require(authentication);
        return catalogService.listInstructorCourses(instructor);
    }

    @PutMapping("/{id}")
    public CourseDto updateMyCourse(@PathVariable Long id,
                                    @Valid @RequestBody InstructorCourseRequest request,
                                    Authentication authentication) {
        User instructor = currentUserService.require(authentication);
        return catalogService.updateInstructorCourse(id, instructor, request);
    }
}
