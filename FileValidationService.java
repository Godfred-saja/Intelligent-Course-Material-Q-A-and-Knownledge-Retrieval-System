package com.courseqa.service;

import com.courseqa.exception.BadRequestException;
import com.courseqa.exception.PayloadTooLargeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Validates an upload before any file or database row is created.
 */
@Service
public class FileValidationService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt", "md");

    private static final Map<String, Set<String>> ALLOWED_CONTENT_TYPES = Map.of(
            "pdf", Set.of("application/pdf"),
            "docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            "txt", Set.of("text/plain"),
            "md", Set.of("text/markdown", "text/x-markdown", "text/plain")
    );

    private static final Map<String, String> CANONICAL_CONTENT_TYPES = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "txt", "text/plain",
            "md", "text/markdown"
    );

    private final long maxBytes;

    public FileValidationService(@Value("${app.upload.max-bytes:20971520}") long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public ValidatedUpload validate(String originalFilename, String declaredContentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("The uploaded file is empty.");
        }
        if (bytes.length > maxBytes) {
            throw new PayloadTooLargeException(
                    "The file exceeds the " + (maxBytes / (1024 * 1024)) + " MB upload limit.");
        }

        String baseName = StringUtils.getFilename(originalFilename);
        if (baseName == null || baseName.isBlank()) {
            throw new BadRequestException("A valid file name is required.");
        }
        baseName = baseName.trim();
        if (baseName.length() > 255 || containsControlCharacters(baseName)) {
            throw new BadRequestException("The file name is invalid or too long.");
        }

        int dotIndex = baseName.lastIndexOf('.');
        if (dotIndex < 1 || dotIndex == baseName.length() - 1) {
            throw new BadRequestException("The file must have a .pdf, .docx, .txt or .md extension.");
        }
        String extension = baseName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Unsupported file type. Upload a PDF, DOCX, TXT or MD document.");
        }

        String baseContentType = normalizeContentType(declaredContentType);
        boolean generic = baseContentType.isBlank() || "application/octet-stream".equals(baseContentType);
        if (!generic && !ALLOWED_CONTENT_TYPES.get(extension).contains(baseContentType)) {
            throw new BadRequestException("The file's content type does not match its extension.");
        }

        switch (extension) {
            case "pdf" -> verifyPdf(bytes);
            case "docx" -> verifyDocx(bytes);
            default -> verifyPlainText(bytes, extension);
        }

        String storedContentType = generic ? CANONICAL_CONTENT_TYPES.get(extension) : baseContentType;
        return new ValidatedUpload(baseName, extension, storedContentType, bytes);
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        int semicolon = contentType.indexOf(';');
        String base = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private boolean containsControlCharacters(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < 32 || ch == 127) {
                return true;
            }
        }
        return false;
    }

    private void verifyPdf(byte[] bytes) {
        if (bytes.length < 5
                || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F' || bytes[4] != '-') {
            throw new BadRequestException("The file does not contain a valid PDF signature.");
        }
    }

    private void verifyDocx(byte[] bytes) {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    return;
                }
            }
        } catch (IOException ex) {
            // handled below with the same user-facing message
        }
        throw new BadRequestException("The file is not a readable DOCX package.");
    }

    private void verifyPlainText(byte[] bytes, String extension) {
        for (byte value : bytes) {
            if (value == 0) {
                throw new BadRequestException("The ." + extension + " file contains binary data.");
            }
        }
    }

    public record ValidatedUpload(
            String originalFileName,
            String extension,
            String contentType,
            byte[] bytes
    ) {
    }
}
