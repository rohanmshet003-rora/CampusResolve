package com.campusresolve.firebase;

import com.campusresolve.service.AuthService;
import com.campusresolve.service.ValidationException;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirebaseIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void mapsJavaPrimitivesAndListsToFirestoreJsonAndBack() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", "Hostel Wi-Fi issue");
        fields.put("upvoteCount", 4L);
        fields.put("escalated", true);
        fields.put("upvotedBy", List.of("uid_1", "uid_2"));
        fields.put("feedbackRating", null);

        JsonObject firestoreDoc = FirestoreValueMapper.toFirestoreDocument(fields);
        firestoreDoc.addProperty("name", "projects/campusresolve-8216e/databases/(default)/documents/complaints/abc123");

        Map<String, Object> decoded = FirestoreValueMapper.fromFirestoreDocument(firestoreDoc);
        assertEquals("abc123", decoded.get("_docId"));
        assertEquals("Hostel Wi-Fi issue", decoded.get("title"));
        assertEquals(4L, decoded.get("upvoteCount"));
        assertEquals(true, decoded.get("escalated"));
        assertEquals(List.of("uid_1", "uid_2"), decoded.get("upvotedBy"));
        assertEquals(null, decoded.get("feedbackRating"));
    }

    @Test
    void compressesImagesWithinFirestoreDocumentSizeLimit() throws Exception {
        BufferedImage img = new BufferedImage(1600, 1200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(Color.BLUE);
        g2.fillRect(0, 0, 1600, 1200);
        g2.dispose();

        Path pngFile = tempDir.resolve("large_photo.png");
        ImageIO.write(img, "png", pngFile.toFile());

        ImageCompressionService compression = new ImageCompressionService();
        String base64 = compression.compressToBase64(pngFile);

        assertNotNull(base64);
        assertTrue(base64.length() <= ImageCompressionService.MAX_BASE64_LENGTH);
        assertTrue(compression.decodeBase64(base64).length > 0);

        Path badFile = tempDir.resolve("notes.txt");
        Files.writeString(badFile, "not an image");
        assertThrows(ValidationException.class, () -> compression.compressToBase64(badFile));
    }

    @Test
    void validatesFirebaseAuthInputsBeforeNetworkCalls() {
        AuthService firebaseAuth = new AuthService(
                new FirebaseAuthClient(),
                new FirestoreClient(),
                new FirestoreComplaintRepository(new FirestoreClient(), new FirebaseAuthClient(), new ImageCompressionService())
        );
        assertTrue(firebaseAuth.isFirebaseEnabled());
        assertThrows(ValidationException.class, () -> firebaseAuth.login("", "pass", null));
        assertThrows(ValidationException.class, () ->
                firebaseAuth.registerStudent("st1", "Student One", "invalid-email", "pass123", "24CS01", "CSE"));
        assertThrows(ValidationException.class, () ->
                firebaseAuth.registerStudent("st1", "Student One", "st1@campus.edu", "123", "24CS01", "CSE"));
    }
}
