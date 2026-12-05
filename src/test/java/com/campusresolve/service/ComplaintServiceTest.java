package com.campusresolve.service;

import com.campusresolve.database.ComplaintDao;
import com.campusresolve.database.DatabaseManager;
import com.campusresolve.database.UserDao;
import com.campusresolve.model.Administrator;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComplaintServiceTest {

    @TempDir
    Path tempDir;

    private ComplaintService complaintService;
    private Student demoStudent;
    private Student secondStudent;
    private Administrator demoAdmin;

    @BeforeEach
    void setUp() {
        String dbUrl = "jdbc:sqlite:" + tempDir.resolve("test_complaints.db");
        DatabaseManager dbManager = new DatabaseManager(dbUrl);
        dbManager.initializeDatabase();

        AuthService authService = new AuthService(new UserDao(dbManager));
        demoStudent = (Student) authService.login("student1", "student123", Role.STUDENT);
        secondStudent = (Student) authService.login("student2", "student123", Role.STUDENT);
        demoAdmin = (Administrator) authService.login("admin", "admin123", Role.ADMIN);

        complaintService = new ComplaintService(
                new ComplaintDao(dbManager),
                new PriorityClassifier(),
                new DepartmentRouter(),
                new DuplicateDetector(),
                new ImageStorageService(tempDir.resolve("uploads"))
        );
    }

    @Test
    void submitsComplaintWithAutoPriorityAndDepartment() {
        Complaint saved = complaintService.submitComplaint(
                demoStudent,
                "Short circuit in Auditorium",
                "Main AC panel had a short circuit and smoke was visible.",
                ComplaintCategory.ELECTRICITY,
                "Main Auditorium",
                null
        );

        assertTrue(saved.getId() > 0);
        assertEquals(Priority.HIGH, saved.getPriority());
        assertEquals(Department.ELECTRICAL, saved.getDepartment());
        assertEquals(ComplaintStatus.PENDING, saved.getStatus());

        assertThrows(ValidationException.class, () -> complaintService.submitComplaint(
                demoStudent, "Hi", "Too short", ComplaintCategory.WIFI, "A1", null
        ));
    }

    @Test
    void updatesStatusTimelineAndAllowsFeedbackOnlyWhenResolved() {
        Complaint saved = complaintService.submitComplaint(
                demoStudent,
                "Classroom fan noisy",
                "Ceiling fan in room 102 is wobbling and making noise.",
                ComplaintCategory.CLASSROOM,
                "Block A - 102",
                Priority.LOW
        );

        assertThrows(ValidationException.class, () ->
                complaintService.submitFeedback(saved.getId(), demoStudent.getId(), 5, "Great!"));

        complaintService.updateComplaintStatus(saved.getId(), ComplaintStatus.IN_PROGRESS, "Technician assigned.", demoAdmin.getFullName());
        complaintService.updateComplaintStatus(saved.getId(), ComplaintStatus.RESOLVED, "Replaced fan bearing.", demoAdmin.getFullName());
        complaintService.submitFeedback(saved.getId(), demoStudent.getId(), 5, "Promptly resolved.");

        List<ComplaintTimelineEvent> timeline = complaintService.getTimeline(saved.getId());
        assertEquals(3, timeline.size());
        assertEquals(ComplaintStatus.PENDING, timeline.get(0).getStatus());
        assertEquals(ComplaintStatus.IN_PROGRESS, timeline.get(1).getStatus());
        assertEquals(ComplaintStatus.RESOLVED, timeline.get(2).getStatus());
    }

    @Test
    void preventsDuplicateUpvotesAndTracksHeatmapAndEscalation() {
        List<Complaint> all = complaintService.getAllComplaints();
        DashboardStats stats = complaintService.computeStats(all);
        assertEquals(all.size(), stats.getTotalCount());

        // Seeded samples include complaints >48h old
        assertTrue(all.stream().anyMatch(Complaint::isEscalated));

        Map<String, Long> heatmap = complaintService.countByLocation(all);
        assertTrue(heatmap.containsKey("Block B - Lab 3"));

        Complaint target = all.stream()
                .filter(c -> c.getStatus() != ComplaintStatus.RESOLVED)
                .findFirst()
                .orElseThrow();

        int beforeVotes = target.getUpvoteCount();
        int afterVotes = complaintService.upvoteComplaint(target.getId(), secondStudent);
        assertEquals(beforeVotes + 1, afterVotes);

        // Duplicate vote by same student must fail
        assertThrows(ValidationException.class,
                () -> complaintService.upvoteComplaint(target.getId(), secondStudent));
    }

    @Test
    void managesBeforeAndAfterPhotoEvidenceWithAccessControl() throws Exception {
        Path img1 = tempDir.resolve("before1.jpg");
        Path img2 = tempDir.resolve("after1.png");
        Files.write(img1, new byte[]{10, 20, 30});
        Files.write(img2, new byte[]{40, 50, 60});

        Complaint saved = complaintService.submitComplaint(
                demoStudent,
                "Leaking roof pipe",
                "Water dripping onto corridor floor near Lab 1.",
                ComplaintCategory.INFRASTRUCTURE,
                "Block B - Corridor",
                Priority.MEDIUM,
                List.of(img1)
        );

        List<ComplaintImage> beforeList = complaintService.getImages(saved.getId(), EvidenceType.BEFORE);
        assertEquals(1, beforeList.size());

        // Student cannot upload AFTER resolution evidence
        assertThrows(ValidationException.class, () ->
                complaintService.attachEvidenceImage(saved.getId(), demoStudent, EvidenceType.AFTER, img2));

        // Admin uploads AFTER resolution evidence
        ComplaintImage afterImg = complaintService.attachEvidenceImage(saved.getId(), demoAdmin, EvidenceType.AFTER, img2);
        assertEquals(1, complaintService.getImages(saved.getId(), EvidenceType.AFTER).size());

        // Replace and remove
        complaintService.replaceEvidenceImage(afterImg.getId(), demoAdmin, img1);
        complaintService.removeEvidenceImage(afterImg.getId(), demoAdmin);
        assertTrue(complaintService.getImages(saved.getId(), EvidenceType.AFTER).isEmpty());
    }
}
