package com.courseqa.service;

import com.courseqa.dto.FaqDto;
import com.courseqa.dto.FaqRequest;
import com.courseqa.exception.ForbiddenException;
import com.courseqa.exception.NotFoundException;
import com.courseqa.model.Course;
import com.courseqa.model.Faq;
import com.courseqa.model.User;
import com.courseqa.repository.FaqRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * FAQ curation. Instructors may manage FAQs for courses they teach;
 * administrators may manage every FAQ.
 */
@Service
public class FaqService {

    private final FaqRepository faqRepository;
    private final CatalogService catalogService;

    public FaqService(FaqRepository faqRepository, CatalogService catalogService) {
        this.faqRepository = faqRepository;
        this.catalogService = catalogService;
    }

    @Transactional(readOnly = true)
    public List<FaqDto> listActive(Long courseId) {
        if (courseId != null) {
            catalogService.requireCourse(courseId);
            return faqRepository.findByActiveTrueAndCourseIdOrderByUpdatedAtDesc(courseId).stream()
                    .map(this::map)
                    .toList();
        }
        return faqRepository.findByActiveTrueOrderByUpdatedAtDesc().stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public List<FaqDto> listForInstructor(User instructor, Long courseId) {
        if (courseId != null) {
            catalogService.requireOwnedCourse(courseId, instructor);
        }
        return faqRepository.findByCourseInstructorIdOrderByUpdatedAtDesc(instructor.getId()).stream()
                .filter(faq -> courseId == null || faq.getCourse().getId().equals(courseId))
                .map(this::map)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FaqDto> listForAdmin(Long courseId) {
        return faqRepository.findAllByOrderByUpdatedAtDesc().stream()
                .filter(faq -> courseId == null || faq.getCourse().getId().equals(courseId))
                .map(this::map)
                .toList();
    }

    @Transactional
    public FaqDto create(User actor, FaqRequest request) {
        Course course = catalogService.requireCourse(request.courseId());
        requireCanManageCourse(actor, course);
        Faq faq = new Faq();
        faq.setCourse(course);
        faq.setQuestion(request.question().trim());
        faq.setAnswer(request.answer().trim());
        faq.setKeywords(cleanKeywords(request.keywords()));
        faq.setActive(request.active() == null || request.active());
        faq.setCreatedBy(actor);
        faq.setUpdatedBy(actor);
        return map(faqRepository.save(faq));
    }

    @Transactional
    public FaqDto update(Long id, User actor, FaqRequest request) {
        Faq faq = requireFaq(id);
        requireCanManageFaq(actor, faq);
        if (!faq.getCourse().getId().equals(request.courseId())) {
            Course newCourse = catalogService.requireCourse(request.courseId());
            requireCanManageCourse(actor, newCourse);
            faq.setCourse(newCourse);
        }
        if (request.question() != null) {
            faq.setQuestion(request.question().trim());
        }
        if (request.answer() != null) {
            faq.setAnswer(request.answer().trim());
        }
        faq.setKeywords(cleanKeywords(request.keywords()));
        if (request.active() != null) {
            faq.setActive(request.active());
        }
        faq.setUpdatedBy(actor);
        return map(faqRepository.save(faq));
    }

    @Transactional
    public FaqDto setActive(Long id, User actor, boolean active) {
        Faq faq = requireFaq(id);
        requireCanManageFaq(actor, faq);
        faq.setActive(active);
        faq.setUpdatedBy(actor);
        return map(faqRepository.save(faq));
    }

    @Transactional
    public void deactivate(Long id, User actor) {
        Faq faq = requireFaq(id);
        requireCanManageFaq(actor, faq);
        faq.setActive(false);
        faq.setUpdatedBy(actor);
        faqRepository.save(faq);
    }

    public FaqDto map(Faq faq) {
        return new FaqDto(
                faq.getId(),
                faq.getCourse().getId(),
                faq.getCourse().getCode(),
                faq.getCourse().getTitle(),
                faq.getQuestion(),
                faq.getAnswer(),
                faq.getKeywords(),
                faq.isActive(),
                faq.getCreatedBy().getFullName(),
                faq.getUpdatedAt()
        );
    }

    private Faq requireFaq(Long id) {
        return faqRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("FAQ not found."));
    }

    private void requireCanManageFaq(User actor, Faq faq) {
        if ("ADMIN".equals(actor.getRoleName())) {
            return;
        }
        if ("INSTRUCTOR".equals(actor.getRoleName())
                && faq.getCourse().getInstructor().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("You can only manage FAQs for your own courses.");
    }

    private void requireCanManageCourse(User actor, Course course) {
        if ("ADMIN".equals(actor.getRoleName())) {
            return;
        }
        if ("INSTRUCTOR".equals(actor.getRoleName())
                && course.getInstructor().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("You can only manage FAQs for your own courses.");
    }

    private String cleanKeywords(String keywords) {
        if (keywords == null || keywords.isBlank()) {
            return null;
        }
        return keywords.trim().toLowerCase(Locale.ROOT);
    }
}
