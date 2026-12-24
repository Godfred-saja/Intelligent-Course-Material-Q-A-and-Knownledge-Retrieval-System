package com.courseqa.repository;

import com.courseqa.model.Faq;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FaqRepository extends JpaRepository<Faq, Long> {

    List<Faq> findByActiveTrueOrderByUpdatedAtDesc();

    List<Faq> findByActiveTrueAndCourseIdOrderByUpdatedAtDesc(Long courseId);

    List<Faq> findByCourseIdOrderByUpdatedAtDesc(Long courseId);

    List<Faq> findAllByOrderByUpdatedAtDesc();

    List<Faq> findByCreatedByIdOrderByUpdatedAtDesc(Long userId);

    List<Faq> findByCourseInstructorIdOrderByUpdatedAtDesc(Long instructorId);

    List<Faq> findByCreatedByIdAndCourseIdOrderByUpdatedAtDesc(Long userId, Long courseId);

    boolean existsByCourseId(Long courseId);

    long countByActiveTrue();

    long countByCourseId(Long courseId);

    long countByCourseIdAndActiveTrue(Long courseId);

    long countByCreatedById(Long userId);

    long countByUpdatedById(Long userId);
}
