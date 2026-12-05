package com.campusresolve.service;

import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.Priority;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PriorityClassifierTest {
    private final PriorityClassifier classifier = new PriorityClassifier();

    @Test
    void detectsHighPriorityFromUrgentKeywords() {
        Priority p1 = classifier.suggestPriority(
                "Sparking switchboard",
                "Electric sparks coming from main board near lab",
                ComplaintCategory.ELECTRICITY
        );
        Priority p2 = classifier.suggestPriority(
                "Water overflow",
                "Sewage overflow in ground floor corridor",
                ComplaintCategory.SANITATION
        );
        assertEquals(Priority.HIGH, p1);
        assertEquals(Priority.HIGH, p2);
    }

    @Test
    void detectsMediumPriorityFromFunctionalIssueKeywords() {
        Priority p = classifier.suggestPriority(
                "Hostel Wi-Fi slow",
                "Internet keeps disconnecting every few minutes",
                ComplaintCategory.WIFI
        );
        assertEquals(Priority.MEDIUM, p);
    }

    @Test
    void detectsLowPriorityForMinorInfrastructureIssues() {
        Priority p = classifier.suggestPriority(
                "Loose wooden chair",
                "One chair in seminar hall has a loose screw and squeaks",
                ComplaintCategory.CLASSROOM
        );
        assertEquals(Priority.LOW, p);
    }
}
