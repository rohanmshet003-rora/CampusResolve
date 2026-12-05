package com.campusresolve.service;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DuplicateDetectorTest {
    private final DuplicateDetector detector = new DuplicateDetector();

    @Test
    void detectsSimilarOpenComplaintsAndIgnoresResolved() {
        Complaint openWifi = new Complaint();
        openWifi.setId(1);
        openWifi.setTitle("Hostel Wi-Fi disconnecting frequently");
        openWifi.setDescription("Wi-Fi drops every 10 minutes on 2nd floor");
        openWifi.setCategory(ComplaintCategory.WIFI);
        openWifi.setLocation("Hostel Block A - 2nd Floor");
        openWifi.setStatus(ComplaintStatus.PENDING);

        Complaint resolvedChair = new Complaint();
        resolvedChair.setId(2);
        resolvedChair.setTitle("Broken chair in LH 101");
        resolvedChair.setDescription("Wooden chair leg broken");
        resolvedChair.setCategory(ComplaintCategory.CLASSROOM);
        resolvedChair.setLocation("LH 101");
        resolvedChair.setStatus(ComplaintStatus.RESOLVED);

        List<Complaint> matches = detector.findSimilarComplaints(
                List.of(openWifi, resolvedChair),
                "Hostel Wi-Fi keeps disconnecting",
                "Internet drops on 2nd floor hostel",
                ComplaintCategory.WIFI,
                "Hostel Block A"
        );
        assertEquals(1, matches.size());
        assertEquals(1, matches.get(0).getId());

        List<Complaint> resolvedMatches = detector.findSimilarComplaints(
                List.of(openWifi, resolvedChair),
                "Broken chair in LH 101",
                "Wooden chair leg broken",
                ComplaintCategory.CLASSROOM,
                "LH 101"
        );
        assertTrue(resolvedMatches.isEmpty());
    }
}
