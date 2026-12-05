package com.campusresolve.service;

import com.campusresolve.model.EvidenceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesValidImagesAndRejectsInvalidExtensionsOrOversizedFiles() throws Exception {
        ImageStorageService storage = new ImageStorageService(tempDir.resolve("uploads"));

        Path validPng = tempDir.resolve("issue.png");
        Files.write(validPng, new byte[]{1, 2, 3, 4, 5});

        String relPath = storage.storeImage(10, EvidenceType.BEFORE, validPng);
        assertTrue(relPath.startsWith("uploads/complaints/10/before_"));
        assertTrue(relPath.endsWith(".png"));
        assertTrue(Files.exists(storage.resolveRelativePath(relPath)));

        Path badExt = tempDir.resolve("document.pdf");
        Files.write(badExt, new byte[]{1, 2, 3});
        assertThrows(ValidationException.class, () -> storage.validateImageFile(badExt));

        Path oversized = tempDir.resolve("huge.jpg");
        Files.write(oversized, new byte[(int) ImageStorageService.MAX_FILE_SIZE_BYTES + 10]);
        assertThrows(ValidationException.class, () -> storage.validateImageFile(oversized));
    }
}
