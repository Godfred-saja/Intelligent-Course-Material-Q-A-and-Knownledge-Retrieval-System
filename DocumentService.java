package com.courseqa.service;

import com.courseqa.dto.DocumentDto;
import com.courseqa.dto.DocumentUpdateRequest;
import com.courseqa.exception.BadRequestException;
import com.courseqa.exception.ForbiddenException;
import com.courseqa.exception.NotFoundException;
import com.courseqa.model.Course;
import com.courseqa.model.CourseDocument;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.model.User;
import com.courseqa.repository.CourseDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Coordinates upload storage, role-aware document access, metadata management
 * and the processing pipeline. Ownership for instructors is derived from the
 * instructor assigned to the course, which is the same rule the admin uses when
 * reassigning a course.
 */
@Service
public class DocumentService {

    private final CourseDocumentRepository documentRepository;
    private final CatalogService catalogService;
    private final FileValidationService validationService;
    private final FileStorageService storageService;
    private final DocumentProcessingService processingService;

    public DocumentService(CourseDocumentRepository documentRepository,
                           CatalogService catalogService,
                           FileValidationService validationService,
                           FileStorageService storageService,
                           DocumentProcessingService processingService) {
        this.documentRepository = documentRepository;
        this.catalogService = catalogService;
        this.validationService = validationService;
        this.storageService = storageService;
        this.processingService = processingService;
    }

    @Transactional
    public DocumentDto upload(User actor, Long courseId, String title, String originalFileName,
                              String contentType, byte[] bytes) {
        if (!"INSTRUCTOR".equals(actor.getRoleName())) {
            throw new ForbiddenException("Only instructors can upload course materials.");
        }
        Course course = catalogService.requireOwnedCourse(courseId, actor);
        FileValidationService.ValidatedUpload upload =
                validationService.validate(originalFileName, contentType, bytes);

        String resolvedTitle = resolveTitle(title, upload.originalFileName());
        String storedName = storageService.store(upload.bytes(), upload.extension());

        try {
            CourseDocument document = new CourseDocument();
            document.setCourse(course);
            document.setUploadedBy(actor);
            document.setTitle(resolvedTitle);
            document.setOriginalFileName(upload.originalFileName());
            document.setStoredFileName(storedName);
            document.setFileExtension(upload.extension());
            document.setContentType(upload.contentType());
            document.setFileSize(upload.bytes().length);
            document.setFileHash(sha256(upload.bytes()));
            document.setProcessingStatus(ProcessingStatus.UPLOADED);
            document.setActive(true);
            document.setChunkCount(0);
            document.setUploadedAt(LocalDateTime.now());

            document = documentRepository.saveAndFlush(document);
            document = processingService.process(document.getId());
            return map(document);
        } catch (RuntimeException ex) {
            storageService.deleteQuietly(storedName);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> listStudentMaterials(Long courseId, String query) {
        if (courseId != null) {
            catalogService.requireCourse(courseId);
        }
        String q = normalizeQuery(query);
        return documentRepository
                .findByActiveTrueAndProcessingStatusOrderByUploadedAtDesc(ProcessingStatus.PROCESSED)
                .stream()
                .filter(document -> courseId == null || document.getCourse().getId().equals(courseId))
                .filter(document -> matches(document, q))
                .map(this::map)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> listInstructorDocuments(User instructor, Long courseId, ProcessingStatus status,
                                                      String query) {
        if (courseId != null) {
            catalogService.requireOwnedCourse(courseId, instructor);
        }
        String q = normalizeQuery(query);
        return documentRepository.findByCourseInstructorIdOrderByUploadedAtDesc(instructor.getId())
                .stream()
                .filter(document -> courseId == null || document.getCourse().getId().equals(courseId))
                .filter(document -> status == null || document.getProcessingStatus() == status)
                .filter(document -> matches(document, q))
                .map(this::map)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> listAdminDocuments(ProcessingStatus status, Long courseId, String query,
                                                Boolean active) {
        String q = normalizeQuery(query);
        return documentRepository.findAllByOrderByUploadedAtDesc().stream()
                .filter(document -> status == null || document.getProcessingStatus() == status)
                .filter(document -> courseId == null || document.getCourse().getId().equals(courseId))
                .filter(document -> active == null || document.isActive() == active)
                .filter(document -> matches(document, q))
                .map(this::map)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentDto getInstructorDocument(Long id, User instructor) {
        return map(requireInstructorDocument(id, instructor));
    }

    @Transactional(readOnly = true)
    public DocumentDto getAdminDocument(Long id) {
        return map(requireDocument(id));
    }

    @Transactional
    public DocumentDto updateInstructorDocument(Long id, User instructor, DocumentUpdateRequest request) {
        CourseDocument document = requireInstructorDocument(id, instructor);
        return map(applyUpdate(document, request));
    }

    @Transactional
    public DocumentDto updateAdminDocument(Long id, DocumentUpdateRequest request) {
        CourseDocument document = requireDocument(id);
        return map(applyUpdate(document, request));
    }

    @Transactional
    public DocumentDto reprocessInstructorDocument(Long id, User instructor) {
        CourseDocument document = requireInstructorDocument(id, instructor);
        return map(processingService.process(document.getId()));
    }

    @Transactional
    public DocumentDto reprocessAdminDocument(Long id) {
        CourseDocument document = requireDocument(id);
        return map(processingService.process(document.getId()));
    }

    @Transactional
    public void deleteInstructorDocument(Long id, User instructor) {
        CourseDocument document = requireInstructorDocument(id, instructor);
        deleteDocument(document);
    }

    @Transactional
    public void deleteAdminDocument(Long id) {
        CourseDocument document = requireDocument(id);
        deleteDocument(document);
    }

    @Transactional(readOnly = true)
    public DownloadFile download(Long id, User actor) {
        CourseDocument document = requireReadableDocument(id, actor);
        Path file = storageService.load(document.getStoredFileName());
        return new DownloadFile(file, document.getContentType(), document.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public ProcessingStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ProcessingStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown document status: " + status);
        }
    }

    public DocumentDto map(CourseDocument document) {
        return new DocumentDto(
                document.getId(),
                document.getTitle(),
                document.getOriginalFileName(),
                document.getFileExtension(),
                document.getContentType(),
                document.getFileSize(),
                document.getCourse().getId(),
                document.getCourse().getCode(),
                document.getCourse().getTitle(),
                document.getUploadedBy().getId(),
                document.getUploadedBy().getFullName(),
                document.getProcessingStatus().name(),
                document.getErrorMessage(),
                document.isActive(),
                document.getPageCount(),
                document.getChunkCount(),
                document.getUploadedAt(),
                document.getProcessedAt()
        );
    }

    public boolean hasInstructorAccess(CourseDocument document, User instructor) {
        return document.getCourse().getInstructor().getId().equals(instructor.getId());
    }

    private CourseDocument applyUpdate(CourseDocument document, DocumentUpdateRequest request) {
        if (request.title() != null) {
            String title = request.title().trim();
            if (title.isBlank()) {
                throw new BadRequestException("Document title cannot be blank.");
            }
            document.setTitle(title);
        }
        if (request.active() != null) {
            document.setActive(request.active());
        }
        return documentRepository.save(document);
    }

    private void deleteDocument(CourseDocument document) {
        String storedName = document.getStoredFileName();
        documentRepository.delete(document);
        documentRepository.flush();
        storageService.deleteQuietly(storedName);
    }

    private CourseDocument requireDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Document not found."));
    }

    private CourseDocument requireInstructorDocument(Long id, User instructor) {
        CourseDocument document = requireDocument(id);
        if (!hasInstructorAccess(document, instructor)) {
            throw new ForbiddenException("You can only manage documents in your own courses.");
        }
        return document;
    }

    private CourseDocument requireReadableDocument(Long id, User actor) {
        CourseDocument document = requireDocument(id);
        String role = actor.getRoleName();
        if ("ADMIN".equals(role)) {
            return document;
        }
        if ("INSTRUCTOR".equals(role)) {
            if (!hasInstructorAccess(document, actor)) {
                throw new ForbiddenException("You can only download documents from your own courses.");
            }
            return document;
        }
        if ("STUDENT".equals(role)) {
            if (!document.isActive() || document.getProcessingStatus() != ProcessingStatus.PROCESSED) {
                throw new NotFoundException("This document is not currently available.");
            }
            return document;
        }
        throw new ForbiddenException("You do not have permission to download this document.");
    }

    private boolean matches(CourseDocument document, String query) {
        if (query.isBlank()) {
            return true;
        }
        String haystack = (document.getTitle() + " " + document.getOriginalFileName() + " "
                + document.getCourse().getCode() + " " + document.getCourse().getTitle()).toLowerCase(Locale.ROOT);
        return haystack.contains(query);
    }

    private String normalizeQuery(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    private String resolveTitle(String requestedTitle, String originalFileName) {
        String title;
        if (requestedTitle != null && !requestedTitle.isBlank()) {
            title = requestedTitle.trim();
            if (title.length() > 200) {
                throw new BadRequestException("Document title must be 200 characters or fewer.");
            }
        } else {
            title = originalFileName;
            int dot = title.lastIndexOf('.');
            if (dot > 0) {
                title = title.substring(0, dot);
            }
            title = title.trim();
            if (title.length() > 200) {
                title = title.substring(0, 200);
            }
        }
        return title.isBlank() ? "Untitled document" : title;
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }

    public record DownloadFile(Path path, String contentType, String fileName) {
    }
}
