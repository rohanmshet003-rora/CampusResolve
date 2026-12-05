package com.campusresolve.firebase;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintImage;
import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.ComplaintTimelineEvent;
import com.campusresolve.model.Department;
import com.campusresolve.model.EvidenceType;
import com.campusresolve.model.Priority;
import com.campusresolve.service.ValidationException;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Cloud Firestore repository implementing complaint CRUD, upvoting, 48-hour escalation,
 * timestamped timeline events, and compressed Base64 photo evidence documents.
 */
public class FirestoreComplaintRepository {
    private final FirestoreClient firestoreClient;
    private final FirebaseAuthClient authClient;
    private final ImageCompressionService compressionService;
    private FirebaseSession activeSession;

    public FirestoreComplaintRepository(FirestoreClient firestoreClient,
                                        FirebaseAuthClient authClient,
                                        ImageCompressionService compressionService) {
        this.firestoreClient = firestoreClient;
        this.authClient = authClient;
        this.compressionService = compressionService;
    }

    public boolean isActiveAdmin() {
        String token = requireToken();
        return firestoreClient.getDocument("users/" + activeSession.getUid(), token)
                .map(profile -> "ADMIN".equals(profile.get("role"))).orElse(false);
    }

    public void setActiveSession(FirebaseSession session) {
        this.activeSession = session;
    }

    public FirebaseSession getActiveSession() {
        return activeSession;
    }

    private String requireToken() {
        if (activeSession == null || activeSession.getIdToken() == null) {
            throw new ValidationException("Please sign in with Firebase first.");
        }
        if (activeSession.isExpired()) {
            authClient.refreshSession(activeSession);
        }
        return activeSession.getIdToken();
    }

    public Complaint insert(Complaint complaint) {
        String token = requireToken();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("studentUid", complaint.getStudentUid());
        fields.put("studentName", complaint.getStudentName());
        fields.put("title", complaint.getTitle());
        fields.put("description", complaint.getDescription());
        fields.put("category", complaint.getCategory().name());
        fields.put("department", complaint.getDepartment().name());
        fields.put("location", complaint.getLocation());
        fields.put("priority", complaint.getPriority().name());
        fields.put("status", complaint.getStatus().name());
        fields.put("upvoteCount", 0L);
        fields.put("upvotedBy", List.of());
        fields.put("escalated", false);
        fields.put("adminRemarks", "");
        fields.put("createdAt", complaint.getCreatedAt().toString());
        fields.put("updatedAt", complaint.getUpdatedAt().toString());
        fields.put("feedbackRating", null);
        fields.put("feedbackComment", null);

        Map<String, Object> created = firestoreClient.createDocument("complaints", null, fields, token);
        String docId = (String) created.get("_docId");
        complaint.setDocumentId(docId);

        addTimelineEvent(docId, ComplaintStatus.PENDING,
                "Complaint registered and routed to " + complaint.getDepartment().getDisplayName() + ".",
                complaint.getStudentName() != null ? complaint.getStudentName() : "Student");
        return complaint;
    }

    public List<Complaint> findAll() {
        String token = requireToken();
        return firestoreClient.listDocuments("complaints", token).stream()
                .map(this::mapDocumentToComplaint)
                .sorted(Comparator.comparing(Complaint::getCreatedAt, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    public List<Complaint> findByStudentUid(String studentUid) {
        return findAll().stream()
                .filter(c -> studentUid != null && studentUid.equals(c.getStudentUid()))
                .collect(Collectors.toList());
    }

    public Optional<Complaint> findByDocumentId(String docId) {
        if (docId == null || docId.isBlank()) {
            return Optional.empty();
        }
        return firestoreClient.getDocument("complaints/" + docId, requireToken())
                .map(this::mapDocumentToComplaint);
    }

    public void updateStatus(String docId, ComplaintStatus status, String adminRemarks, String actorName) {
        String token = requireToken();
        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("status", status.name());
        patch.put("adminRemarks", adminRemarks == null ? "" : adminRemarks);
        patch.put("updatedAt", LocalDateTime.now().toString());

        firestoreClient.patchDocument("complaints/" + docId, patch,
                List.of("status", "adminRemarks", "updatedAt"), token);

        String note = (adminRemarks != null && !adminRemarks.isBlank())
                ? adminRemarks
                : "Status changed to " + status.getDisplayName();
        addTimelineEvent(docId, status, note, actorName);
    }

    public void updateFeedback(String docId, int rating, String comment) {
        String token = requireToken();
        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("feedbackRating", (long) rating);
        patch.put("feedbackComment", comment == null ? "" : comment);
        patch.put("updatedAt", LocalDateTime.now().toString());

        firestoreClient.patchDocument("complaints/" + docId, patch,
                List.of("feedbackRating", "feedbackComment", "updatedAt"), token);
    }

    public int addUpvote(Complaint complaint, String studentUid) {
        String token = requireToken();
        List<String> updatedVoters = new ArrayList<>(complaint.getUpvotedBy());
        if (updatedVoters.contains(studentUid)) {
            throw new ValidationException("You have already upvoted this complaint.");
        }
        updatedVoters.add(studentUid);
        int newCount = complaint.getUpvoteCount() + 1;

        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("upvoteCount", (long) newCount);
        patch.put("upvotedBy", updatedVoters);
        patch.put("updatedAt", LocalDateTime.now().toString());

        firestoreClient.patchDocument("complaints/" + complaint.getDocumentId(), patch,
                List.of("upvoteCount", "upvotedBy", "updatedAt"), token);
        return newCount;
    }

    public void markEscalated(String docId, ComplaintStatus currentStatus) {
        String token = requireToken();
        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("escalated", true);
        patch.put("updatedAt", LocalDateTime.now().toString());

        firestoreClient.patchDocument("complaints/" + docId, patch,
                List.of("escalated", "updatedAt"), token);

        addTimelineEvent(docId, currentStatus,
                "Auto-escalated: unresolved for more than 48 hours.", "System Escalation");
    }

    public void addTimelineEvent(String docId, ComplaintStatus status, String note, String actorName) {
        String token = requireToken();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("status", status.name());
        fields.put("note", note == null ? "" : note);
        fields.put("actorName", actorName == null ? "System" : actorName);
        fields.put("createdAt", LocalDateTime.now().toString());
        firestoreClient.createDocument("complaints/" + docId + "/timeline", status == ComplaintStatus.PENDING && note.startsWith("Complaint registered and routed to ") ? "initial" : null, fields, token);
    }

    public List<ComplaintTimelineEvent> getTimeline(String docId) {
        String token = requireToken();
        return firestoreClient.listDocuments("complaints/" + docId + "/timeline", token).stream()
                .map(m -> new ComplaintTimelineEvent(
                        0,
                        0,
                        ComplaintStatus.fromString((String) m.get("status")),
                        (String) m.get("note"),
                        (String) m.get("actorName"),
                        LocalDateTime.parse((String) m.get("createdAt"))
                ))
                .sorted(Comparator.comparing(ComplaintTimelineEvent::getCreatedAt))
                .collect(Collectors.toList());
    }

    public ComplaintImage addCompressedImage(String docId, EvidenceType type, Path sourceFile, String uploaderUid) {
        String token = requireToken();
        String base64 = compressionService.compressToBase64(sourceFile);
        String now = LocalDateTime.now().toString();

        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("evidenceType", type.name());
        fields.put("originalFileName", sourceFile.getFileName().toString());
        fields.put("mimeType", "image/jpeg");
        fields.put("base64Data", base64);
        fields.put("uploadedByUid", uploaderUid);
        fields.put("uploadedAt", now);

        Map<String, Object> created = firestoreClient.createDocument(
                "complaints/" + docId + "/images", null, fields, token);
        ComplaintImage img = new ComplaintImage(
                0, 0, type, "firestore://complaints/" + docId + "/images/" + created.get("_docId"),
                sourceFile.getFileName().toString(), LocalDateTime.parse(now));
        img.setDocumentId((String) created.get("_docId"));
        img.setBase64Data(base64);
        return img;
    }

    public List<ComplaintImage> getImages(String docId, EvidenceType type) {
        String token = requireToken();
        return firestoreClient.listDocuments("complaints/" + docId + "/images", token).stream()
                .filter(m -> type.name().equals(m.get("evidenceType")))
                .map(m -> {
                    ComplaintImage img = new ComplaintImage(
                            0, 0, type,
                            "firestore://complaints/" + docId + "/images/" + m.get("_docId"),
                            (String) m.get("originalFileName"),
                            LocalDateTime.parse((String) m.get("uploadedAt"))
                    );
                    img.setDocumentId((String) m.get("_docId"));
                    img.setBase64Data((String) m.get("base64Data"));
                    return img;
                })
                .sorted(Comparator.comparing(ComplaintImage::getUploadedAt))
                .collect(Collectors.toList());
    }

    public void replaceCompressedImage(String complaintDocId, String imageDocId, Path newSourceFile) {
        String token = requireToken();
        String base64 = compressionService.compressToBase64(newSourceFile);
        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("base64Data", base64);
        patch.put("originalFileName", newSourceFile.getFileName().toString());
        patch.put("uploadedAt", LocalDateTime.now().toString());
        firestoreClient.patchDocument("complaints/" + complaintDocId + "/images/" + imageDocId,
                patch, List.of("base64Data", "originalFileName", "uploadedAt"), token);
    }

    public void deleteImage(String complaintDocId, String imageDocId) {
        firestoreClient.deleteDocument("complaints/" + complaintDocId + "/images/" + imageDocId, requireToken());
    }

    private Complaint mapDocumentToComplaint(Map<String, Object> m) {
        Long upvotes = (Long) m.getOrDefault("upvoteCount", 0L);
        Boolean escalated = (Boolean) m.getOrDefault("escalated", Boolean.FALSE);
        Long ratingLong = (Long) m.get("feedbackRating");
        Integer rating = ratingLong != null ? ratingLong.intValue() : null;

        List<String> voters = new ArrayList<>();
        Object rawVoters = m.get("upvotedBy");
        if (rawVoters instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    voters.add(item.toString());
                }
            }
        }

        Complaint c = new Complaint(
                0,
                0,
                (String) m.getOrDefault("studentName", "Student"),
                (String) m.getOrDefault("title", ""),
                (String) m.getOrDefault("description", ""),
                ComplaintCategory.fromString((String) m.get("category")),
                Department.fromString((String) m.get("department")),
                (String) m.getOrDefault("location", ""),
                Priority.fromString((String) m.get("priority")),
                ComplaintStatus.fromString((String) m.get("status")),
                upvotes.intValue(),
                Boolean.TRUE.equals(escalated),
                (String) m.get("adminRemarks"),
                LocalDateTime.parse((String) m.get("createdAt")),
                LocalDateTime.parse((String) m.get("updatedAt")),
                rating,
                (String) m.get("feedbackComment")
        );
        c.setDocumentId((String) m.get("_docId"));
        c.setStudentUid((String) m.get("studentUid"));
        c.setUpvotedBy(voters);
        return c;
    }
}
