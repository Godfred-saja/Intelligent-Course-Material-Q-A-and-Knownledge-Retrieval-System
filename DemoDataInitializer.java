package com.courseqa.config;

import com.courseqa.dto.DocumentDto;
import com.courseqa.model.Course;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.model.User;
import com.courseqa.repository.CourseDocumentRepository;
import com.courseqa.repository.CourseRepository;
import com.courseqa.service.DocumentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * On first run, imports the bundled sample materials through the real upload
 * and processing pipeline. The app_metadata marker makes this a one-time demo
 * bootstrap: sample documents deleted by an administrator do not come back.
 */
@Component
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String MARKER = "demo_materials_v1";

    private static final List<DemoMaterial> MATERIALS = List.of(
            new DemoMaterial("sample-materials/CS201_Chapter2_Trees_and_Searching.pdf", "CS201",
                    "Chapter 2: Trees and Searching", "CS201_Chapter2_Trees_and_Searching.pdf", "application/pdf"),
            new DemoMaterial("sample-materials/CS201_Course_Syllabus.docx", "CS201",
                    "CS201 Course Syllabus", "CS201_Course_Syllabus.docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            new DemoMaterial("sample-materials/CS305_Database_Normalization_Notes.txt", "CS305",
                    "Database Normalization Notes", "CS305_Database_Normalization_Notes.txt", "text/plain"),
            new DemoMaterial("sample-materials/CS305_SQL_Quick_Reference.md", "CS305",
                    "SQL Quick Reference", "CS305_SQL_Quick_Reference.md", "text/markdown")
    );

    private final JdbcTemplate jdbc;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final DocumentService documentService;

    public DemoDataInitializer(JdbcTemplate jdbc,
                               CourseRepository courseRepository,
                               CourseDocumentRepository documentRepository,
                               DocumentService documentService) {
        this.jdbc = jdbc;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.documentService = documentService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void importDemoMaterials() {
        if (markerPresent()) {
            return;
        }

        log.info("Importing the bundled sample course materials through the normal ingestion pipeline...");
        boolean allReady = true;
        for (DemoMaterial material : MATERIALS) {
            try {
                Course course = courseRepository.findByCode(material.courseCode()).orElse(null);
                if (course == null) {
                    log.warn("Demo import skipped: course {} does not exist.", material.courseCode());
                    allReady = false;
                    continue;
                }
                if (documentRepository.existsByCourseIdAndOriginalFileNameAndProcessingStatus(
                        course.getId(), material.fileName(), ProcessingStatus.PROCESSED)) {
                    continue;
                }
                if (documentRepository.existsByCourseIdAndOriginalFileName(course.getId(), material.fileName())) {
                    log.warn("Demo material {} already exists but is not processed; leaving it for manual review.",
                            material.fileName());
                    allReady = false;
                    continue;
                }

                ClassPathResource resource = new ClassPathResource(material.resourcePath());
                if (!resource.exists()) {
                    log.warn("Bundled demo resource is missing: {}", material.resourcePath());
                    allReady = false;
                    continue;
                }
                User instructor = course.getInstructor();
                DocumentDto document = documentService.upload(
                        instructor,
                        course.getId(),
                        material.title(),
                        material.fileName(),
                        material.contentType(),
                        resource.getInputStream().readAllBytes());
                if (!ProcessingStatus.PROCESSED.name().equals(document.processingStatus())) {
                    log.warn("Demo material {} was imported but processing status is {}: {}",
                            material.fileName(), document.processingStatus(), document.errorMessage());
                    allReady = false;
                } else {
                    log.info("Demo material processed: {} ({} chunks)", document.title(), document.chunkCount());
                }
            } catch (Exception ex) {
                log.warn("Demo material import failed for {}: {}", material.fileName(), ex.getMessage());
                allReady = false;
            }
        }

        if (allReady) {
            jdbc.update("INSERT IGNORE INTO app_metadata (meta_key, meta_value, created_at) VALUES (?, ?, NOW(6))",
                    MARKER, "completed");
            log.info("Bundled sample materials are ready.");
        } else {
            log.warn("Some sample materials could not be imported; they will be retried on the next startup.");
        }
    }

    private boolean markerPresent() {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM app_metadata WHERE meta_key = ?", Integer.class, MARKER);
        return count != null && count > 0;
    }

    private record DemoMaterial(String resourcePath, String courseCode, String title, String fileName,
                                String contentType) {
    }
}
