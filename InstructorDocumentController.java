package com.courseqa.controller;

import com.courseqa.dto.DocumentDto;
import com.courseqa.dto.DocumentUpdateRequest;
import com.courseqa.exception.BadRequestException;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.model.User;
import com.courseqa.service.CurrentUserService;
import com.courseqa.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/instructor/documents")
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorDocumentController {

    private final DocumentService documentService;
    private final CurrentUserService currentUserService;

    public InstructorDocumentController(DocumentService documentService,
                                        CurrentUserService currentUserService) {
        this.documentService = documentService;
        this.currentUserService = currentUserService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentDto> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam("courseId") Long courseId,
                                              @RequestParam(required = false) String title,
                                              Authentication authentication) throws IOException {
        User actor = currentUserService.require(authentication);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose a non-empty document to upload.");
        }
        DocumentDto document = documentService.upload(
                actor, courseId, title, file.getOriginalFilename(), file.getContentType(), file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED).body(document);
    }

    @GetMapping
    public List<DocumentDto> list(@RequestParam(required = false) Long courseId,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) String query,
                                  Authentication authentication) {
        User actor = currentUserService.require(authentication);
        ProcessingStatus parsed = documentService.parseStatus(status);
        return documentService.listInstructorDocuments(actor, courseId, parsed, query);
    }

    @GetMapping("/{id}")
    public DocumentDto get(@PathVariable Long id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return documentService.getInstructorDocument(id, actor);
    }

    @PatchMapping("/{id}")
    public DocumentDto update(@PathVariable Long id,
                              @Valid @RequestBody DocumentUpdateRequest request,
                              Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return documentService.updateInstructorDocument(id, actor, request);
    }

    @PostMapping("/{id}/reprocess")
    public DocumentDto reprocess(@PathVariable Long id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return documentService.reprocessInstructorDocument(id, actor);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        documentService.deleteInstructorDocument(id, actor);
        return ResponseEntity.noContent().build();
    }
}
