package com.courseqa.controller;

import com.courseqa.dto.CategoryDto;
import com.courseqa.dto.CourseDto;
import com.courseqa.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return catalogService.listCategories();
    }

    @GetMapping("/courses")
    public List<CourseDto> courses() {
        return catalogService.listCourses();
    }

    @GetMapping("/courses/{id}")
    public CourseDto course(@PathVariable Long id) {
        return catalogService.getCourse(id);
    }
}
