package com.campusresolve.service;

import com.campusresolve.model.EvidenceType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Validates and stores JPG/JPEG/PNG photo evidence locally under uploads/complaints/<id>/
 * using relative paths suitable for SQLite persistence.
 */
public class ImageStorageService {
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final int MAX_IMAGES_PER_TYPE = 3;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private final Path baseDirectory;

    public ImageStorageService() {
        this(Paths.get("uploads"));
    }

    public ImageStorageService(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
    }

    /**
     * Validates an image file's existence, extension (JPG/JPEG/PNG), and size (<= 5 MB).
     */
    public void validateImageFile(Path sourceFile) {
        if (sourceFile == null || !Files.exists(sourceFile) || !Files.isRegularFile(sourceFile)) {
            throw new ValidationException("Selected image file does not exist.");
        }
        String fileName = sourceFile.getFileName().toString();
        String ext = extractExtension(fileName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ValidationException("Only JPG, JPEG, and PNG images are supported.");
        }
        try {
            long size = Files.size(sourceFile);
            if (size <= 0) {
                throw new ValidationException("Image file cannot be empty.");
            }
            if (size > MAX_FILE_SIZE_BYTES) {
                throw new ValidationException("Image size exceeds the 5 MB maximum limit.");
            }
        } catch (IOException ex) {
            throw new ValidationException("Unable to read image file size: " + ex.getMessage());
        }
    }

    /**
     * Copies a validated image into uploads/complaints/<complaintId>/ and returns its relative path.
     */
    public String storeImage(int complaintId, EvidenceType type, Path sourceFile) {
        validateImageFile(sourceFile);
        String ext = extractExtension(sourceFile.getFileName().toString());
        String prefix = type == EvidenceType.BEFORE ? "before" : "after";
        String storedName = prefix + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;

        Path complaintDir = baseDirectory.resolve("complaints").resolve(String.valueOf(complaintId));
        Path targetFile = complaintDir.resolve(storedName);
        try {
            Files.createDirectories(complaintDir);
            Files.copy(sourceFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
            return baseDirectory.getFileName().toString()
                    + "/complaints/" + complaintId + "/" + storedName;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store evidence image", ex);
        }
    }

    /**
     * Resolves a stored relative path against the workspace or base directory parent.
     */
    public Path resolveRelativePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        Path direct = Paths.get(relativePath);
        if (Files.exists(direct)) {
            return direct;
        }
        Path parentBase = baseDirectory.getParent();
        if (parentBase != null) {
            Path resolved = parentBase.resolve(relativePath);
            if (Files.exists(resolved)) {
                return resolved;
            }
        }
        return direct;
    }

    /**
     * Deletes a locally stored evidence file if present.
     */
    public void deleteStoredFile(String relativePath) {
        try {
            Path p = resolveRelativePath(relativePath);
            if (p != null && Files.exists(p)) {
                Files.delete(p);
            }
        } catch (IOException ignored) {
            // Non-fatal cleanup
        }
    }

    private String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
