package com.courseqa.service;

import com.courseqa.dto.CategoryDto;
import com.courseqa.dto.CategoryRequest;
import com.courseqa.dto.CourseDto;
import com.courseqa.dto.CourseRequest;
import com.courseqa.dto.InstructorCourseRequest;
import com.courseqa.exception.BadRequestException;
import com.courseqa.exception.ConflictException;
import com.courseqa.exception.NotFoundException;
import com.courseqa.model.Category;
import com.courseqa.model.Course;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.model.User;
import com.courseqa.repository.CategoryRepository;
import com.courseqa.repository.CourseDocumentRepository;
import com.courseqa.repository.CourseRepository;
import com.courseqa.repository.FaqRepository;
import com.courseqa.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Course and category catalogue logic. Reads are available to all signed-in
 * roles; write methods are called only by guarded admin/instructor endpoints.
 */
@Service
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final FaqRepository faqRepository;
    private final UserRepository userRepository;

    public CatalogService(CategoryRepository categoryRepository,
                          CourseRepository courseRepository,
                          CourseDocumentRepository documentRepository,
                          FaqRepository faqRepository,
                          UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.faqRepository = faqRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(this::mapCategory)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseDto> listCourses() {
        return courseRepository.findAllByOrderByCodeAsc().stream()
                .map(this::mapCourse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseDto getCourse(Long id) {
        return mapCourse(requireCourse(id));
    }

    @Transactional
    public CategoryDto createCategory(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A category with that name already exists.");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(trimToNull(request.description()));
        return mapCategory(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDto updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found."));
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("A category with that name already exists.");
        }
        category.setName(name);
        category.setDescription(trimToNull(request.description()));
        return mapCategory(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found."));
        if (courseRepository.countByCategoryId(id) > 0) {
            throw new ConflictException("This category still has courses. Reassign or remove them first.");
        }
        categoryRepository.delete(category);
    }

    @Transactional
    public CourseDto createCourse(CourseRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (courseRepository.existsByCode(code)) {
            throw new ConflictException("A course with that code already exists.");
        }
        Course course = new Course();
        applyCourseRequest(course, request, code);
        return mapCourse(courseRepository.save(course));
    }

    @Transactional
    public CourseDto updateCourse(Long id, CourseRequest request) {
        Course course = requireCourse(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (courseRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("A course with that code already exists.");
        }
        applyCourseRequest(course, request, code);
        return mapCourse(courseRepository.save(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = requireCourse(id);
        if (documentRepository.countByCourseId(id) > 0 || faqRepository.countByCourseId(id) > 0) {
            throw new ConflictException("This course still has documents or FAQs. Remove them before deleting the course.");
        }
        courseRepository.delete(course);
    }

    @Transactional(readOnly = true)
    public List<CourseDto> listInstructorCourses(User instructor) {
        return courseRepository.findByInstructorIdOrderByCodeAsc(instructor.getId()).stream()
                .map(this::mapCourse)
                .toList();
    }

    @Transactional
    public CourseDto updateInstructorCourse(Long id, User instructor, InstructorCourseRequest request) {
        Course course = requireCourse(id);
        if (!course.getInstructor().getId().equals(instructor.getId())) {
            throw new com.courseqa.exception.ForbiddenException("You can only edit your own courses.");
        }
        course.setTitle(request.title().trim());
        course.setDescription(trimToNull(request.description()));
        return mapCourse(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public Course requireOwnedCourse(Long courseId, User instructor) {
        Course course = requireCourse(courseId);
        if (!course.getInstructor().getId().equals(instructor.getId())) {
            throw new com.courseqa.exception.ForbiddenException("You can only work with your own courses.");
        }
        return course;
    }

    @Transactional(readOnly = true)
    public Course requireCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Course not found."));
    }

    private void applyCourseRequest(Course course, CourseRequest request, String code) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found."));
        User instructor = userRepository.findById(request.instructorId())
                .orElseThrow(() -> new NotFoundException("Instructor not found."));
        if (!"INSTRUCTOR".equals(instructor.getRoleName())) {
            throw new BadRequestException("The selected user is not an instructor.");
        }
        boolean changingInstructor = course.getInstructor() == null
                || !course.getInstructor().getId().equals(instructor.getId());
        if (changingInstructor && !instructor.isActive()) {
            throw new BadRequestException("The selected instructor account is inactive.");
        }
        course.setCode(code);
        course.setTitle(request.title().trim());
        course.setDescription(trimToNull(request.description()));
        course.setCategory(category);
        course.setInstructor(instructor);
    }

    private CategoryDto mapCategory(Category category) {
        return new CategoryDto(
                category.getId(),
                category.getName(),
                category.getDescription(),
                courseRepository.countByCategoryId(category.getId())
        );
    }

    private CourseDto mapCourse(Course course) {
        Long courseId = course.getId();
        return new CourseDto(
                courseId,
                course.getCode(),
                course.getTitle(),
                course.getDescription(),
                course.getCategory().getId(),
                course.getCategory().getName(),
                course.getInstructor().getId(),
                course.getInstructor().getFullName(),
                documentRepository.countByCourseId(courseId),
                documentRepository.countByCourseIdAndActiveTrueAndProcessingStatus(courseId, ProcessingStatus.PROCESSED),
                faqRepository.countByCourseId(courseId),
                faqRepository.countByCourseIdAndActiveTrue(courseId)
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
