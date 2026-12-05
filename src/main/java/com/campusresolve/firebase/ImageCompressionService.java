package com.campusresolve.firebase;

import com.campusresolve.service.ImageStorageService;
import com.campusresolve.service.ValidationException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Iterator;

/**
 * Compresses JPG/JPEG/PNG images into size-limited Base64 payloads (<= 550 KB)
 * for Spark-plan Cloud Firestore image documents without paid Firebase Storage.
 */
public class ImageCompressionService {
    public static final int MAX_BASE64_LENGTH = 550_000;
    private static final int MAX_DIMENSION = 960;

    private final ImageStorageService validator = new ImageStorageService();

    /**
     * Validates an image file (JPG/JPEG/PNG, <= 5 MB) and returns compressed Base64 JPEG data.
     */
    public String compressToBase64(Path sourceFile) {
        validator.validateImageFile(sourceFile);
        try {
            BufferedImage original = ImageIO.read(sourceFile.toFile());
            if (original == null) {
                throw new ValidationException("Unsupported or corrupted image file.");
            }
            BufferedImage rgbImage = scaleAndConvertToRgb(original);

            float quality = 0.80f;
            String base64;
            do {
                byte[] bytes = encodeJpeg(rgbImage, quality);
                base64 = Base64.getEncoder().encodeToString(bytes);
                quality -= 0.15f;
            } while (base64.length() > MAX_BASE64_LENGTH && quality >= 0.25f);

            if (base64.length() > MAX_BASE64_LENGTH) {
                throw new ValidationException("Image remains too large after compression for Firestore storage.");
            }
            return base64;
        } catch (IOException ex) {
            throw new ValidationException("Failed to process image: " + ex.getMessage());
        }
    }

    public byte[] decodeBase64(String base64Data) {
        if (base64Data == null || base64Data.isBlank()) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(base64Data);
    }

    private BufferedImage scaleAndConvertToRgb(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        double scale = Math.min(1.0, (double) MAX_DIMENSION / Math.max(w, h));
        int targetW = Math.max(1, (int) Math.round(w * scale));
        int targetH = Math.max(1, (int) Math.round(h * scale));

        BufferedImage out = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setColor(java.awt.Color.WHITE);
        g2.fillRect(0, 0, targetW, targetH);
        g2.drawImage(src, 0, 0, targetW, targetH, null);
        g2.dispose();
        return out;
    }

    private byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        ImageWriter writer = writers.next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);

        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }
}
