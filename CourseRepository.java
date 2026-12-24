package com.courseqa.repository;

import com.courseqa.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    List<Course> findAllByOrderByCodeAsc();

    List<Course> findByInstructorIdOrderByCodeAsc(Long instructorId);

    long countByCategoryId(Long categoryId);

    long countByInstructorId(Long instructorId);

    long countByInstructorIdAndIdIn(Long instructorId, List<Long> ids);
}
