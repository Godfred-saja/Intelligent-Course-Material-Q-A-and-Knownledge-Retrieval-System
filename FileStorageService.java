package com.courseqa.service;

import com.courseqa.exception.NotFoundException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Binds uploaded bytes to generated local file names. The storage root is
 * outside the static web resources, and no user-supplied path is ever used.
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final Path root;

    public FileStorageService(@Value("${app.storage.upload-dir:./storage/uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    void createRoot() {
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to create the upload directory: " + root, ex);
        }
    }

    public String store(byte[] bytes, String extension) {
        String storedName = UUID.randomUUID() + "." + extension.toLowerCase();
        Path target = safeResolve(storedName);
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
            return storedName;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to store the uploaded file.", ex);
        }
    }

    public Path load(String storedName) {
        Path file = safeResolve(storedName);
        if (!Files.isRegularFile(file)) {
            throw new NotFoundException("The stored document file is missing.");
        }
        return file;
    }

    public void deleteQuietly(String storedName) {
        try {
            Files.deleteIfExists(safeResolve(storedName));
        } catch (Exception ex) {
            log.warn("Could not remove stored file {}: {}", storedName, ex.getMessage());
        }
    }

    public Path getRoot() {
        return root;
    }

    private Path safeResolve(String storedName) {
        if (storedName == null || storedName.isBlank() || storedName.contains("/") || storedName.contains("\\")) {
            throw new IllegalArgumentException("Invalid stored file name.");
        }
        Path resolved = root.resolve(storedName).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Stored path escapes the upload directory.");
        }
        return resolved;
    }
}
