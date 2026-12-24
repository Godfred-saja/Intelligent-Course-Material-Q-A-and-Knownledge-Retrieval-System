package com.courseqa.controller;

import com.courseqa.dto.DocumentDto;
import com.courseqa.dto.DocumentUpdateRequest;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/documents")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDocumentController {

    private final DocumentService documentService;

    public AdminDocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentDto> list(@RequestParam(required = false) String status,
                                  @RequestParam(required = false) Long courseId,
                                  @RequestParam(required = false) String query,
                                  @RequestParam(required = false) Boolean active) {
        ProcessingStatus parsed = documentService.parseStatus(status);
        return documentService.listAdminDocuments(parsed, courseId, query, active);
    }

    @GetMapping("/{id}")
    public DocumentDto get(@PathVariable Long id) {
        return documentService.getAdminDocument(id);
    }

    @PatchMapping("/{id}")
    public DocumentDto update(@PathVariable Long id, @Valid @RequestBody DocumentUpdateRequest request) {
        return documentService.updateAdminDocument(id, request);
    }

    @PostMapping("/{id}/reprocess")
    public DocumentDto reprocess(@PathVariable Long id) {
        return documentService.reprocessAdminDocument(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.deleteAdminDocument(id);
        return ResponseEntity.noContent().build();
    }
}
