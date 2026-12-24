package com.courseqa.service;

import com.courseqa.exception.DocumentProcessingException;
import com.courseqa.model.CourseDocument;
import com.courseqa.model.KnowledgeChunk;
import com.courseqa.model.ProcessingStatus;
import com.courseqa.repository.CourseDocumentRepository;
import com.courseqa.repository.KnowledgeChunkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Converts a stored document into a fresh set of knowledge chunks and records
 * a truthful PROCESSED or FAILED state. A failed extraction never leaves the
 * document searchable.
 */
@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);

    private final CourseDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final FileStorageService storageService;
    private final TextExtractorService extractorService;
    private final TextChunker textChunker;

    public DocumentProcessingService(CourseDocumentRepository documentRepository,
                                     KnowledgeChunkRepository chunkRepository,
                                     FileStorageService storageService,
                                     TextExtractorService extractorService,
                                     TextChunker textChunker) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.storageService = storageService;
        this.extractorService = extractorService;
        this.textChunker = textChunker;
    }

    @Transactional
    public CourseDocument process(Long documentId) {
        CourseDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document disappeared before processing."));

        document.setProcessingStatus(ProcessingStatus.PROCESSING);
        document.setErrorMessage(null);
        document = documentRepository.saveAndFlush(document);

        ExtractedDocument extracted;
        List<ChunkDraft> drafts;
        try {
            Path file = storageService.load(document.getStoredFileName());
            extracted = extractorService.extract(file, document.getFileExtension());
            drafts = textChunker.chunk(extracted);
        } catch (DocumentProcessingException ex) {
            log.info("Could not process document {} ({}): {}", document.getId(),
                    document.getOriginalFileName(), ex.getMessage());
            return markFailed(document, ex.getMessage());
        } catch (RuntimeException ex) {
            log.warn("Unexpected processing failure for document {}: {}", document.getId(), ex.getMessage());
            return markFailed(document, "The document could not be processed because it is unreadable.");
        }

        chunkRepository.deleteAllByDocumentId(document.getId());

        List<KnowledgeChunk> chunks = new ArrayList<>();
        int index = 1;
        for (ChunkDraft draft : drafts) {
            KnowledgeChunk chunk = new KnowledgeChunk();
            chunk.setDocument(document);
            chunk.setChunkIndex(index++);
            chunk.setPageNumber(draft.pageNumber());
            chunk.setContent(draft.content());
            chunk.setCharacterCount(draft.content().length());
            chunks.add(chunk);
        }
        chunkRepository.saveAll(chunks);

        document.setPageCount(extracted.pageCount());
        document.setChunkCount(chunks.size());
        document.setProcessingStatus(ProcessingStatus.PROCESSED);
        document.setProcessedAt(LocalDateTime.now());
        document.setErrorMessage(null);
        return documentRepository.save(document);
    }

    private CourseDocument markFailed(CourseDocument document, String message) {
        chunkRepository.deleteAllByDocumentId(document.getId());
        document.setProcessingStatus(ProcessingStatus.FAILED);
        document.setErrorMessage(truncate(message, 1000));
        document.setChunkCount(0);
        document.setPageCount(null);
        document.setProcessedAt(null);
        return documentRepository.save(document);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
