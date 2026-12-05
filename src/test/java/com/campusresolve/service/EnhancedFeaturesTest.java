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
import com.campusresolve.model.Department;
import com.campusresolve.model.EvidenceType;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnhancedFeaturesTest {

    @TempDir
    Path tempDir;

    private ComplaintService complaintService;
    private Student student1;
    private Student student2;
    private Administrator admin;

    @BeforeEach
    void setUp() {
        String dbUrl = "jdbc:sqlite:" + tempDir.resolve("test_enhanced.db");
        DatabaseManager dbManager = new DatabaseManager(dbUrl);
        dbManager.initializeDatabase();

        AuthService authService = new AuthService(new UserDao(dbManager));
        student1 = (Student) authService.login("student1", "student123", Role.STUDENT);
        student2 = (Student) authService.login("student2", "student123", Role.STUDENT);
        admin = (Administrator) authService.login("admin", "admin123", Role.ADMIN);

        complaintService = new ComplaintService(
                new ComplaintDao(dbManager),
                new PriorityClassifier(),
                new DepartmentRouter(),
                new DuplicateDetector(),
                new ImageStorageService(tempDir.resolve("uploads"))
        );
    }

    @Test
    void upvotingPreventsDuplicateVotesAndTracksCount() {
        Complaint c = complaintService.submitComplaint(
                student1, "Slow Wi-Fi in Library", "Wi-Fi is dropping frequently on 1st floor.",
                ComplaintCategory.WIFI, "Central Library", null);

        assertEquals(Department.IT_NETWORK, c.getDepartment());
        int count = complaintService.upvoteComplaint(c.getId(), student2);
        assertEquals(1, count);
        assertTrue(complaintService.hasStudentUpvoted(c.getId(), student2.getId()));

        assertThrows(ValidationException.class,
                () -> complaintService.upvoteComplaint(c.getId(), student2));
    }

    @Test
    void recordsTimelineAndEscalatesOverdueSeededComplaints() {
        List<Complaint> all = complaintService.getAllComplaints();
        assertTrue(all.stream().anyMatch(Complaint::isEscalated));

        Complaint c = complaintService.submitComplaint(
                student1, "Broken pipe near Hostel", "Pipe is leaking continuously near stairs.",
                ComplaintCategory.SANITATION, "Hostel Block A", null);
        complaintService.updateComplaintStatus(c.getId(), ComplaintStatus.IN_PROGRESS, "Plumber assigned.", admin.getFullName());
        complaintService.updateComplaintStatus(c.getId(), ComplaintStatus.RESOLVED, "Pipe replaced.", admin.getFullName());

        List<ComplaintTimelineEvent> timeline = complaintService.getTimeline(c.getId());
        assertEquals(3, timeline.size());
        assertEquals(ComplaintStatus.PENDING, timeline.get(0).getStatus());
        assertEquals(ComplaintStatus.IN_PROGRESS, timeline.get(1).getStatus());
        assertEquals(ComplaintStatus.RESOLVED, timeline.get(2).getStatus());
    }

    @Test
    void managesBeforeAndAfterPhotoEvidenceWithAccessControl() throws Exception {
        Path img1 = tempDir.resolve("before1.png");
        Path img2 = tempDir.resolve("after1.jpg");
        Path img3 = tempDir.resolve("after2.jpeg");
        Files.write(img1, new byte[]{10, 20, 30});
        Files.write(img2, new byte[]{40, 50, 60});
        Files.write(img3, new byte[]{70, 80, 90});

        Complaint c = complaintService.submitComplaint(
                student1, "Damaged switchboard", "Switchboard cover cracked in Lab 1.",
                ComplaintCategory.ELECTRICITY, "Lab 1", null, List.of(img1));

        List<ComplaintImage> before = complaintService.getImages(c.getId(), EvidenceType.BEFORE);
        assertEquals(1, before.size());

        // Student cannot upload AFTER evidence
        assertThrows(ValidationException.class,
                () -> complaintService.attachEvidenceImage(c.getId(), student1, EvidenceType.AFTER, img2));

        // Admin uploads, replaces, and removes AFTER evidence
        ComplaintImage afterImg = complaintService.attachEvidenceImage(c.getId(), admin, EvidenceType.AFTER, img2);
        complaintService.replaceEvidenceImage(afterImg.getId(), admin, img3);
        assertEquals(1, complaintService.getImages(c.getId(), EvidenceType.AFTER).size());
        complaintService.removeEvidenceImage(afterImg.getId(), admin);
        assertFalse(complaintService.getImages(c.getId(), EvidenceType.AFTER).size() > 0);
    }

    @Test
    void computesLocationHeatmapCounts() {
        Map<String, Long> heatmap = complaintService.countByLocation(complaintService.getAllComplaints());
        assertFalse(heatmap.isEmpty());
    }
}
