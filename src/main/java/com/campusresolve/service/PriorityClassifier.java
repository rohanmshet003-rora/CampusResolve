package com.campusresolve.service;

import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.Priority;

import java.util.List;
import java.util.Locale;

/**
 * Suggests complaint priority automatically using keyword-based classification
 * and Java Stream API matching.
 */
public class PriorityClassifier {

    private static final List<String> HIGH_KEYWORDS = List.of(
            "fire", "spark", "sparking", "short circuit", "shock", "electrocution",
            "flood", "flooding", "overflow", "sewage", "collapse", "broken glass",
            "emergency", "urgent", "danger", "hazard", "unsafe", "blackout",
            "no power", "power outage", "gas leak", "smoke"
    );

    private static final List<String> MEDIUM_KEYWORDS = List.of(
            "slow", "disconnect", "disconnection", "wifi", "internet", "network",
            "flicker", "flickering", "not working", "damaged", "broken", "leak",
            "leaking", "clogged", "smell", "dirty", "projector", "ac", "fan",
            "water", "switch", "socket", "router"
    );

    /**
     * Classifies a complaint's priority based on title, description, and category.
     */
    public Priority suggestPriority(String title, String description, ComplaintCategory category) {
        String combinedText = ((title == null ? "" : title) + " "
                + (description == null ? "" : description))
                .toLowerCase(Locale.ROOT);

        boolean matchesHigh = HIGH_KEYWORDS.stream()
                .anyMatch(combinedText::contains);
        if (matchesHigh) {
            return Priority.HIGH;
        }

        boolean matchesMedium = MEDIUM_KEYWORDS.stream()
                .anyMatch(combinedText::contains);
        if (matchesMedium) {
            return Priority.MEDIUM;
        }

        // Category fallback heuristic when no specific keyword matches
        if (category == ComplaintCategory.ELECTRICITY || category == ComplaintCategory.SANITATION) {
            return Priority.MEDIUM;
        }
        return Priority.LOW;
    }
}
