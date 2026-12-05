package com.campusresolve.model;

import java.time.LocalDateTime;

/**
 * Represents an attached photo evidence record stored as a relative path in SQLite.
 */
public class ComplaintImage {
    private int id;
    private String documentId;
    private int complaintId;
    private EvidenceType evidenceType;
    private String relativePath;
    private String base64Data;
    private String originalFileName;
    private LocalDateTime uploadedAt;

    public ComplaintImage(int id, int complaintId, EvidenceType evidenceType,
                          String relativePath, String originalFileName, LocalDateTime uploadedAt) {
        this.id = id;
        this.complaintId = complaintId;
        this.evidenceType = evidenceType;
        this.relativePath = relativePath;
        this.originalFileName = originalFileName;
        this.uploadedAt = uploadedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getBase64Data() {
        return base64Data;
    }

    public void setBase64Data(String base64Data) {
        this.base64Data = base64Data;
    }

    public int getComplaintId() {
        return complaintId;
    }

    public EvidenceType getEvidenceType() {
        return evidenceType;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
