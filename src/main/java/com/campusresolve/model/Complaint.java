package com.campusresolve.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Encapsulates a campus complaint, its classification, resolution status, and student feedback.
 */
public class Complaint {
    private int id;
    private String documentId;
    private int studentId;
    private String studentUid;
    private String studentName;
    private List<String> upvotedBy = new java.util.ArrayList<>();
    private String title;
    private String description;
    private ComplaintCategory category;
    private Department department;
    private String location;
    private Priority priority;
    private ComplaintStatus status;
    private int upvoteCount;
    private boolean escalated;
    private String adminRemarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer feedbackRating; // 1 to 5, null if not yet rated
    private String feedbackComment;

    public Complaint() {
        this.status = ComplaintStatus.PENDING;
        this.priority = Priority.LOW;
        this.department = Department.CIVIL_INFRASTRUCTURE;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Complaint(int id, int studentId, String studentName, String title, String description,
                     ComplaintCategory category, Department department, String location, Priority priority,
                     ComplaintStatus status, int upvoteCount, boolean escalated, String adminRemarks,
                     LocalDateTime createdAt, LocalDateTime updatedAt,
                     Integer feedbackRating, String feedbackComment) {
        this.id = id;
        this.studentId = studentId;
        this.studentName = studentName;
        this.title = title;
        this.description = description;
        this.category = category;
        this.department = department != null ? department : Department.CIVIL_INFRASTRUCTURE;
        this.location = location;
        this.priority = priority;
        this.status = status;
        this.upvoteCount = upvoteCount;
        this.escalated = escalated;
        this.adminRemarks = adminRemarks;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.feedbackRating = feedbackRating;
        this.feedbackComment = feedbackComment;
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

    public String getStudentUid() {
        return studentUid;
    }

    public void setStudentUid(String studentUid) {
        this.studentUid = studentUid;
    }

    public java.util.List<String> getUpvotedBy() {
        return upvotedBy;
    }

    public void setUpvotedBy(java.util.List<String> upvotedBy) {
        this.upvotedBy = upvotedBy != null ? new java.util.ArrayList<>(upvotedBy) : new java.util.ArrayList<>();
    }

    public String getDisplayId() {
        return documentId != null && !documentId.isBlank()
                ? (documentId.length() > 6 ? documentId.substring(0, 6) : documentId)
                : String.valueOf(id);
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public void setCategory(ComplaintCategory category) {
        this.category = category;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public int getUpvoteCount() {
        return upvoteCount;
    }

    public void setUpvoteCount(int upvoteCount) {
        this.upvoteCount = upvoteCount;
    }

    public boolean isEscalated() {
        return escalated;
    }

    public void setEscalated(boolean escalated) {
        this.escalated = escalated;
    }

    /**
     * Returns true if the complaint is unresolved and older than 48 hours.
     */
    public boolean isOverdue48Hours() {
        return status != ComplaintStatus.RESOLVED
                && createdAt != null
                && createdAt.isBefore(LocalDateTime.now().minusHours(48));
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String adminRemarks) {
        this.adminRemarks = adminRemarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getFeedbackRating() {
        return feedbackRating;
    }

    public void setFeedbackRating(Integer feedbackRating) {
        this.feedbackRating = feedbackRating;
    }

    public String getFeedbackComment() {
        return feedbackComment;
    }

    public void setFeedbackComment(String feedbackComment) {
        this.feedbackComment = feedbackComment;
    }

    public boolean hasFeedback() {
        return feedbackRating != null;
    }
}
