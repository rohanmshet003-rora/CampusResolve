package com.campusresolve.service;

import com.campusresolve.database.ComplaintDao;
import com.campusresolve.firebase.FirestoreComplaintRepository;
import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintImage;
import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.ComplaintTimelineEvent;
import com.campusresolve.model.DashboardStats;
import com.campusresolve.model.Department;
import com.campusresolve.model.EvidenceType;
import com.campusresolve.model.Priority;
import com.campusresolve.model.Role;
import com.campusresolve.model.Student;
import com.campusresolve.model.User;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Core business service supporting Cloud Firestore (primary) and SQLite DAO (backup/tests).
 */
public class ComplaintService {
    private final ComplaintDao complaintDao;
    private final FirestoreComplaintRepository firestoreRepo;
    private final PriorityClassifier priorityClassifier;
    private final DepartmentRouter departmentRouter;
    private final DuplicateDetector duplicateDetector;
    private final ImageStorageService imageStorageService;

    public ComplaintService(ComplaintDao complaintDao, PriorityClassifier priorityClassifier) {
        this(complaintDao, priorityClassifier, new DepartmentRouter(),
                new DuplicateDetector(), new ImageStorageService());
    }

    public ComplaintService(ComplaintDao complaintDao,
                            PriorityClassifier priorityClassifier,
                            DepartmentRouter departmentRouter,
                            DuplicateDetector duplicateDetector,
                            ImageStorageService imageStorageService) {
        this.complaintDao = complaintDao;
        this.firestoreRepo = null;
        this.priorityClassifier = priorityClassifier;
        this.departmentRouter = departmentRouter;
        this.duplicateDetector = duplicateDetector;
        this.imageStorageService = imageStorageService;
    }

    public ComplaintService(FirestoreComplaintRepository firestoreRepo,
                            PriorityClassifier priorityClassifier) {
        this.complaintDao = null;
        this.firestoreRepo = firestoreRepo;
        this.priorityClassifier = priorityClassifier;
        this.departmentRouter = new DepartmentRouter();
        this.duplicateDetector = new DuplicateDetector();
        this.imageStorageService = new ImageStorageService();
    }

    public boolean isFirebaseEnabled() {
        return firestoreRepo != null;
    }

    public Priority suggestPriority(String title, String description, ComplaintCategory category) {
        return priorityClassifier.suggestPriority(title, description, category);
    }

    public Department suggestDepartment(String title, String description, ComplaintCategory category) {
        return departmentRouter.assignDepartment(title, description, category);
    }

    public List<Complaint> findPotentialDuplicates(String title, String description,
                                                   ComplaintCategory category, String location) {
        List<Complaint> all = isFirebaseEnabled() ? firestoreRepo.findAll() : complaintDao.findAll();
        return duplicateDetector.findSimilarComplaints(all, title, description, category, location);
    }

    public Complaint submitComplaint(Student student, String title, String description,
                                     ComplaintCategory category, String location, Priority chosenPriority) {
        return submitComplaint(student, title, description, category, location, chosenPriority, List.of());
    }

    public Complaint submitComplaint(Student student, String title, String description,
                                     ComplaintCategory category, String location,
                                     Priority chosenPriority, List<Path> evidencePhotos) {
        if (student == null || (!isFirebaseEnabled() && student.getId() <= 0)
                || (isFirebaseEnabled() && (student.getFirebaseUid() == null || student.getFirebaseUid().isBlank()))) {
            throw new ValidationException("Valid student session is required.");
        }
        String cleanTitle = requireNonEmpty(title, "Complaint title", 5);
        String cleanDesc = requireNonEmpty(description, "Description", 10);
        String cleanLocation = requireNonEmpty(location, "Location / Room", 3);
        if (category == null) {
            throw new ValidationException("Please select a complaint category.");
        }

        if (evidencePhotos != null) {
            if (evidencePhotos.size() > ImageStorageService.MAX_IMAGES_PER_TYPE) {
                throw new ValidationException("You can attach at most "
                        + ImageStorageService.MAX_IMAGES_PER_TYPE + " images.");
            }
            for (Path p : evidencePhotos) {
                imageStorageService.validateImageFile(p);
            }
        }

        Priority effectivePriority = chosenPriority != null
                ? chosenPriority
                : priorityClassifier.suggestPriority(cleanTitle, cleanDesc, category);
        Department assignedDept = departmentRouter.assignDepartment(cleanTitle, cleanDesc, category);

        Complaint complaint = new Complaint();
        complaint.setStudentId(student.getId());
        complaint.setStudentUid(student.getFirebaseUid());
        complaint.setStudentName(student.getFullName());
        complaint.setTitle(cleanTitle);
        complaint.setDescription(cleanDesc);
        complaint.setCategory(category);
        complaint.setDepartment(assignedDept);
        complaint.setLocation(cleanLocation);
        complaint.setPriority(effectivePriority);
        complaint.setStatus(ComplaintStatus.PENDING);
        complaint.setCreatedAt(LocalDateTime.now());
        complaint.setUpdatedAt(LocalDateTime.now());

        if (isFirebaseEnabled()) {
            Complaint saved = firestoreRepo.insert(complaint);
            if (evidencePhotos != null) {
                for (Path photo : evidencePhotos) {
                    firestoreRepo.addCompressedImage(
                            saved.getDocumentId(), EvidenceType.BEFORE, photo, student.getFirebaseUid());
                }
            }
            return saved;
        }

        Complaint saved = complaintDao.insert(complaint);
        if (evidencePhotos != null) {
            for (Path photo : evidencePhotos) {
                String relPath = imageStorageService.storeImage(saved.getId(), EvidenceType.BEFORE, photo);
                complaintDao.addImage(new ComplaintImage(
                        0, saved.getId(), EvidenceType.BEFORE, relPath,
                        photo.getFileName().toString(), LocalDateTime.now()
                ));
            }
        }
        return saved;
    }

    public List<Complaint> getAllComplaints() {
        escalateOverdueComplaints();
        return isFirebaseEnabled() ? firestoreRepo.findAll() : complaintDao.findAll();
    }

    public List<Complaint> getComplaintsForStudent(Student student) {
        escalateOverdueComplaints();
        return isFirebaseEnabled()
                ? firestoreRepo.findByStudentUid(student.getFirebaseUid())
                : complaintDao.findByStudentId(student.getId());
    }

    public List<Complaint> getComplaintsForStudent(int studentId) {
        escalateOverdueComplaints();
        return complaintDao.findByStudentId(studentId);
    }

    public int escalateOverdueComplaints() {
        if (isFirebaseEnabled() && !firestoreRepo.isActiveAdmin()) return 0;
        List<Complaint> all = isFirebaseEnabled() ? firestoreRepo.findAll() : complaintDao.findAll();
        List<Complaint> overdue = all.stream()
                .filter(c -> c.isOverdue48Hours() && !c.isEscalated())
                .collect(Collectors.toList());

        if (isFirebaseEnabled()) {
            overdue.forEach(c -> firestoreRepo.markEscalated(c.getDocumentId(), c.getStatus()));
        } else {
            overdue.forEach(c -> complaintDao.markEscalated(c.getId(), c.getStatus()));
        }
        return overdue.size();
    }

    public int upvoteComplaint(Complaint complaint, Student student) {
        if (student == null) {
            throw new ValidationException("Only logged-in students can upvote complaints.");
        }
        if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
            throw new ValidationException("Resolved complaints cannot be upvoted.");
        }
        if (isFirebaseEnabled()) {
            return firestoreRepo.addUpvote(complaint, student.getFirebaseUid());
        }
        return upvoteComplaint(complaint.getId(), student);
    }

    public int upvoteComplaint(int complaintId, Student student) {
        if (student == null || student.getId() <= 0) {
            throw new ValidationException("Only logged-in students can upvote complaints.");
        }
        Complaint existing = complaintDao.findById(complaintId)
                .orElseThrow(() -> new ValidationException("Complaint #" + complaintId + " not found."));
        if (existing.getStatus() == ComplaintStatus.RESOLVED) {
            throw new ValidationException("Resolved complaints cannot be upvoted.");
        }
        if (complaintDao.hasStudentUpvoted(complaintId, student.getId())) {
            throw new ValidationException("You have already upvoted complaint #" + complaintId + ".");
        }
        return complaintDao.addUpvote(complaintId, student.getId());
    }

    public boolean hasStudentUpvoted(Complaint complaint, Student student) {
        if (complaint == null || student == null) {
            return false;
        }
        if (isFirebaseEnabled()) {
            return student.getFirebaseUid() != null && complaint.getUpvotedBy().contains(student.getFirebaseUid());
        }
        return complaintDao.hasStudentUpvoted(complaint.getId(), student.getId());
    }

    public boolean hasStudentUpvoted(int complaintId, int studentId) {
        return complaintDao.hasStudentUpvoted(complaintId, studentId);
    }

    public List<Complaint> searchAndFilter(List<Complaint> source,
                                           String query,
                                           ComplaintCategory categoryFilter,
                                           ComplaintStatus statusFilter,
                                           Priority priorityFilter,
                                           boolean sortByPriorityFirst) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        Comparator<Complaint> comparator = sortByPriorityFirst
                ? Comparator.comparing(Complaint::isEscalated, Comparator.reverseOrder())
                            .thenComparingInt((Complaint c) -> c.getPriority().getSortOrder())
                            .thenComparingInt((Complaint c) -> -c.getUpvoteCount())
                            .thenComparing(Complaint::getCreatedAt, Comparator.reverseOrder())
                : Comparator.comparing(Complaint::getCreatedAt, Comparator.reverseOrder());

        return source.stream()
                .filter(c -> categoryFilter == null || c.getCategory() == categoryFilter)
                .filter(c -> statusFilter == null || c.getStatus() == statusFilter)
                .filter(c -> priorityFilter == null || c.getPriority() == priorityFilter)
                .filter(c -> normalizedQuery.isEmpty() || matchesQuery(c, normalizedQuery))
                .sorted(comparator)
                .collect(Collectors.toList());
    }

    public void updateComplaintStatus(Complaint complaint, ComplaintStatus newStatus,
                                      String adminRemarks, String actorName) {
        if (newStatus == null) {
            throw new ValidationException("Please select a valid status.");
        }
        String cleanRemarks = adminRemarks == null ? "" : adminRemarks.trim();
        if (newStatus == ComplaintStatus.RESOLVED && cleanRemarks.isEmpty()) {
            cleanRemarks = "Resolved by " + complaint.getDepartment().getDisplayName() + ".";
        }
        if (isFirebaseEnabled()) {
            firestoreRepo.updateStatus(complaint.getDocumentId(), newStatus, cleanRemarks, actorName);
        } else {
            updateComplaintStatus(complaint.getId(), newStatus, cleanRemarks, actorName);
        }
    }

    public void updateComplaintStatus(int complaintId, ComplaintStatus newStatus, String adminRemarks) {
        updateComplaintStatus(complaintId, newStatus, adminRemarks, "Administrator");
    }

    public void updateComplaintStatus(int complaintId, ComplaintStatus newStatus,
                                      String adminRemarks, String actorName) {
        if (newStatus == null) {
            throw new ValidationException("Please select a valid status.");
        }
        Complaint existing = complaintDao.findById(complaintId)
                .orElseThrow(() -> new ValidationException("Complaint #" + complaintId + " not found."));

        String cleanRemarks = adminRemarks == null ? "" : adminRemarks.trim();
        if (newStatus == ComplaintStatus.RESOLVED && cleanRemarks.isEmpty()) {
            cleanRemarks = "Resolved by " + existing.getDepartment().getDisplayName() + ".";
        }
        complaintDao.updateStatus(existing.getId(), newStatus, cleanRemarks,
                actorName == null || actorName.isBlank() ? "Administrator" : actorName);
    }

    public void submitFeedback(Complaint complaint, Student student, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5.");
        }
        if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ValidationException("Feedback can only be submitted for resolved complaints.");
        }
        String cleanComment = comment == null ? "" : comment.trim();
        if (isFirebaseEnabled()) {
            if (!Objects.equals(complaint.getStudentUid(), student.getFirebaseUid())) {
                throw new ValidationException("You can only rate your own complaints.");
            }
            firestoreRepo.updateFeedback(complaint.getDocumentId(), rating, cleanComment);
        } else {
            submitFeedback(complaint.getId(), student.getId(), rating, cleanComment);
        }
    }

    public void submitFeedback(int complaintId, int studentId, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5.");
        }
        Complaint complaint = complaintDao.findById(complaintId)
                .orElseThrow(() -> new ValidationException("Complaint not found."));
        if (complaint.getStudentId() != studentId) {
            throw new ValidationException("You can only rate your own complaints.");
        }
        if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ValidationException("Feedback can only be submitted for resolved complaints.");
        }
        complaintDao.updateFeedback(complaintId, rating, comment == null ? "" : comment.trim());
    }

    public List<ComplaintTimelineEvent> getTimeline(Complaint complaint) {
        if (isFirebaseEnabled()) {
            return firestoreRepo.getTimeline(complaint.getDocumentId());
        }
        return complaintDao.getTimeline(complaint.getId());
    }

    public List<ComplaintTimelineEvent> getTimeline(int complaintId) {
        return complaintDao.getTimeline(complaintId);
    }

    public List<ComplaintImage> getImages(Complaint complaint, EvidenceType type) {
        if (isFirebaseEnabled()) {
            return firestoreRepo.getImages(complaint.getDocumentId(), type);
        }
        return complaintDao.getImages(complaint.getId(), type);
    }

    public List<ComplaintImage> getImages(int complaintId, EvidenceType type) {
        return complaintDao.getImages(complaintId, type);
    }

    public ComplaintImage attachEvidenceImage(Complaint complaint, User actor, EvidenceType type, Path sourceFile) {
        if (actor == null) {
            throw new ValidationException("Authentication is required to attach images.");
        }
        if (isFirebaseEnabled()) {
            if (type == EvidenceType.BEFORE
                    && (actor.getRole() != Role.STUDENT || !Objects.equals(complaint.getStudentUid(), actor.getFirebaseUid()))) {
                throw new ValidationException("Only the submitting student can attach issue photos.");
            }
            if (type == EvidenceType.AFTER && actor.getRole() != Role.ADMIN) {
                throw new ValidationException("Only an administrator can upload resolution evidence.");
            }
            if (firestoreRepo.getImages(complaint.getDocumentId(), type).size() >= ImageStorageService.MAX_IMAGES_PER_TYPE) {
                throw new ValidationException("Maximum of " + ImageStorageService.MAX_IMAGES_PER_TYPE + " images allowed.");
            }
            return firestoreRepo.addCompressedImage(complaint.getDocumentId(), type, sourceFile, actor.getFirebaseUid());
        }
        return attachEvidenceImage(complaint.getId(), actor, type, sourceFile);
    }

    public ComplaintImage attachEvidenceImage(int complaintId, User actor, EvidenceType type, Path sourceFile) {
        if (actor == null) {
            throw new ValidationException("Authentication is required to attach images.");
        }
        Complaint complaint = complaintDao.findById(complaintId)
                .orElseThrow(() -> new ValidationException("Complaint #" + complaintId + " not found."));

        if (type == EvidenceType.BEFORE && (actor.getRole() != Role.STUDENT || complaint.getStudentId() != actor.getId())) {
            throw new ValidationException("Only the submitting student can attach issue photos.");
        }
        if (type == EvidenceType.AFTER && actor.getRole() != Role.ADMIN) {
            throw new ValidationException("Only an administrator can upload resolution evidence.");
        }

        List<ComplaintImage> existing = complaintDao.getImages(complaintId, type);
        if (existing.size() >= ImageStorageService.MAX_IMAGES_PER_TYPE) {
            throw new ValidationException("Maximum of " + ImageStorageService.MAX_IMAGES_PER_TYPE
                    + " " + type.getDisplayName() + " images allowed.");
        }

        String relPath = imageStorageService.storeImage(complaintId, type, sourceFile);
        return complaintDao.addImage(new ComplaintImage(
                0, complaintId, type, relPath,
                sourceFile.getFileName().toString(), LocalDateTime.now()
        ));
    }

    public void replaceEvidenceImage(Complaint complaint, ComplaintImage img, User actor, Path newSourceFile) {
        if (isFirebaseEnabled()) {
            validateFirebaseImageAccess(complaint, img, actor);
            firestoreRepo.replaceCompressedImage(complaint.getDocumentId(), img.getDocumentId(), newSourceFile);
        } else {
            replaceEvidenceImage(img.getId(), actor, newSourceFile);
        }
    }

    public void replaceEvidenceImage(int imageId, User actor, Path newSourceFile) {
        ComplaintImage existing = complaintDao.findImageById(imageId)
                .orElseThrow(() -> new ValidationException("Image record not found."));
        validateImageAccess(existing, actor);

        String newRelPath = imageStorageService.storeImage(existing.getComplaintId(), existing.getEvidenceType(), newSourceFile);
        imageStorageService.deleteStoredFile(existing.getRelativePath());
        complaintDao.updateImagePath(imageId, newRelPath, newSourceFile.getFileName().toString());
    }

    public void removeEvidenceImage(Complaint complaint, ComplaintImage img, User actor) {
        if (isFirebaseEnabled()) {
            validateFirebaseImageAccess(complaint, img, actor);
            firestoreRepo.deleteImage(complaint.getDocumentId(), img.getDocumentId());
        } else {
            removeEvidenceImage(img.getId(), actor);
        }
    }

    public void removeEvidenceImage(int imageId, User actor) {
        ComplaintImage existing = complaintDao.findImageById(imageId)
                .orElseThrow(() -> new ValidationException("Image record not found."));
        validateImageAccess(existing, actor);

        imageStorageService.deleteStoredFile(existing.getRelativePath());
        complaintDao.deleteImage(imageId);
    }

    public Path resolveImagePath(ComplaintImage image) {
        return imageStorageService.resolveRelativePath(image.getRelativePath());
    }

    private void validateFirebaseImageAccess(Complaint complaint, ComplaintImage img, User actor) {
        if (actor == null) {
            throw new ValidationException("Authentication required.");
        }
        if (img.getEvidenceType() == EvidenceType.AFTER && actor.getRole() != Role.ADMIN) {
            throw new ValidationException("Only administrators can modify resolution evidence.");
        }
        if (img.getEvidenceType() == EvidenceType.BEFORE
                && (actor.getRole() != Role.STUDENT || !Objects.equals(complaint.getStudentUid(), actor.getFirebaseUid()))) {
            throw new ValidationException("You can only modify your own complaint images.");
        }
    }

    private void validateImageAccess(ComplaintImage image, User actor) {
        if (actor == null) {
            throw new ValidationException("Authentication required.");
        }
        if (image.getEvidenceType() == EvidenceType.AFTER && actor.getRole() != Role.ADMIN) {
            throw new ValidationException("Only administrators can modify resolution evidence.");
        }
        if (image.getEvidenceType() == EvidenceType.BEFORE) {
            Complaint c = complaintDao.findById(image.getComplaintId())
                    .orElseThrow(() -> new ValidationException("Complaint not found."));
            if (actor.getRole() != Role.STUDENT || c.getStudentId() != actor.getId()) {
                throw new ValidationException("You can only modify your own complaint images.");
            }
        }
    }

    public DashboardStats computeStats(List<Complaint> complaints) {
        long total = complaints.size();
        long pending = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.PENDING).count();
        long inProgress = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.IN_PROGRESS).count();
        long resolved = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).count();
        long highPriority = complaints.stream()
                .filter(c -> c.getPriority() == Priority.HIGH && c.getStatus() != ComplaintStatus.RESOLVED)
                .count();
        double avgRating = complaints.stream()
                .filter(Complaint::hasFeedback)
                .mapToInt(Complaint::getFeedbackRating)
                .average()
                .orElse(0.0);

        return new DashboardStats(total, pending, inProgress, resolved, highPriority, avgRating);
    }

    public Map<ComplaintCategory, Long> countByCategory(List<Complaint> complaints) {
        return complaints.stream()
                .collect(Collectors.groupingBy(Complaint::getCategory, Collectors.counting()));
    }

    public Map<String, Long> countByLocation(List<Complaint> complaints) {
        return complaints.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getLocation() == null ? "Unknown" : c.getLocation().trim(),
                        Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new));
    }

    private boolean matchesQuery(Complaint c, String q) {
        return c.getDisplayId().toLowerCase(Locale.ROOT).contains(q)
                || containsIgnoreCase(c.getTitle(), q)
                || containsIgnoreCase(c.getDescription(), q)
                || containsIgnoreCase(c.getLocation(), q)
                || containsIgnoreCase(c.getStudentName(), q)
                || containsIgnoreCase(c.getDepartment().getDisplayName(), q);
    }

    private boolean containsIgnoreCase(String value, String queryLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(queryLower);
    }

    private String requireNonEmpty(String value, String fieldName, int minLength) {
        if (value == null || value.trim().length() < minLength) {
            throw new ValidationException(fieldName + " must be at least " + minLength + " characters.");
        }
        return value.trim();
    }
}
