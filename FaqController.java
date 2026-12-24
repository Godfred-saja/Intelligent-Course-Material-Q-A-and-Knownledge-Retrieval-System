package com.courseqa.controller;

import com.courseqa.dto.FaqDto;
import com.courseqa.dto.FaqRequest;
import com.courseqa.dto.FaqStatusRequest;
import com.courseqa.model.User;
import com.courseqa.service.CurrentUserService;
import com.courseqa.service.FaqService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class FaqController {

    private final FaqService faqService;
    private final CurrentUserService currentUserService;

    public FaqController(FaqService faqService, CurrentUserService currentUserService) {
        this.faqService = faqService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/faqs")
    public List<FaqDto> activeFaqs(@RequestParam(required = false) Long courseId) {
        return faqService.listActive(courseId);
    }

    @GetMapping("/instructor/faqs")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public List<FaqDto> instructorFaqs(@RequestParam(required = false) Long courseId,
                                       Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return faqService.listForInstructor(actor, courseId);
    }

    @GetMapping("/admin/faqs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<FaqDto> adminFaqs(@RequestParam(required = false) Long courseId) {
        return faqService.listForAdmin(courseId);
    }

    @PostMapping("/faqs")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public FaqDto create(@Valid @RequestBody FaqRequest request, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return faqService.create(actor, request);
    }

    @PutMapping("/faqs/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public FaqDto update(@PathVariable Long id, @Valid @RequestBody FaqRequest request,
                         Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return faqService.update(id, actor, request);
    }

    @PatchMapping("/faqs/{id}/status")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public FaqDto status(@PathVariable Long id, @Valid @RequestBody FaqStatusRequest request,
                         Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return faqService.setActive(id, actor, Boolean.TRUE.equals(request.active()));
    }

    @DeleteMapping("/faqs/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        faqService.deactivate(id, actor);
        return ResponseEntity.noContent().build();
    }
}
