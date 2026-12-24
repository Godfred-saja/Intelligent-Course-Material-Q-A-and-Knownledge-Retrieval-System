package com.courseqa.repository;

import com.courseqa.model.CourseDocument;
import com.courseqa.model.ProcessingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseDocumentRepository extends JpaRepository<CourseDocument, Long> {

    List<CourseDocument> findAllByOrderByUploadedAtDesc();

    List<CourseDocument> findByUploadedByIdOrderByUploadedAtDesc(Long uploadedById);

    List<CourseDocument> findByCourseInstructorIdOrderByUploadedAtDesc(Long instructorId);

    List<CourseDocument> findByCourseIdOrderByUploadedAtDesc(Long courseId);

    List<CourseDocument> findByActiveTrueAndProcessingStatusOrderByUploadedAtDesc(ProcessingStatus processingStatus);

    Optional<CourseDocument> findByIdAndUploadedById(Long id, Long uploadedById);

    boolean existsByCourseIdAndOriginalFileName(Long courseId, String originalFileName);

    boolean existsByCourseIdAndOriginalFileNameAndProcessingStatus(Long courseId, String originalFileName,
                                                                   ProcessingStatus processingStatus);

    long countByCourseId(Long courseId);

    long countByCourseIdAndActiveTrueAndProcessingStatus(Long courseId, ProcessingStatus processingStatus);

    long countByActiveTrueAndProcessingStatus(ProcessingStatus processingStatus);

    long countByProcessingStatus(ProcessingStatus processingStatus);

    long countByActiveTrue();

    long countByUploadedById(Long uploadedById);

    long countByUploadedByIdAndProcessingStatus(Long uploadedById, ProcessingStatus processingStatus);
}
