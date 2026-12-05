package com.campusresolve.service;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintStatus;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Detects potential duplicate complaints using Java Stream API token overlap,
 * category matching, and location similarity.
 */
public class DuplicateDetector {
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "is", "are", "in", "on", "at", "and", "or", "to", "for", "of",
            "a", "an", "not", "very", "near", "from", "with", "this", "that", "it"
    );

    /**
     * Finds active (non-resolved) complaints similar to the candidate submission.
     */
    public List<Complaint> findSimilarComplaints(List<Complaint> existing,
                                                 String title,
                                                 String description,
                                                 ComplaintCategory category,
                                                 String location) {
        Set<String> candidateTokens = tokenize((title == null ? "" : title) + " "
                + (description == null ? "" : description));
        String cleanLoc = location == null ? "" : location.trim().toLowerCase(Locale.ROOT);

        if (candidateTokens.isEmpty() && cleanLoc.isEmpty()) {
            return List.of();
        }

        return existing.stream()
                .filter(c -> c.getStatus() != ComplaintStatus.RESOLVED)
                .filter(c -> isSimilar(c, candidateTokens, category, cleanLoc))
                .limit(5)
                .collect(Collectors.toList());
    }

    private boolean isSimilar(Complaint existing, Set<String> candidateTokens,
                              ComplaintCategory category, String candidateLoc) {
        boolean sameCategory = category != null && existing.getCategory() == category;
        String existingLoc = existing.getLocation() == null ? "" : existing.getLocation().toLowerCase(Locale.ROOT);
        boolean locationMatches = !candidateLoc.isEmpty() && !existingLoc.isEmpty()
                && (existingLoc.contains(candidateLoc) || candidateLoc.contains(existingLoc));

        Set<String> existingTokens = tokenize(existing.getTitle() + " " + existing.getDescription());
        double similarity = jaccardSimilarity(candidateTokens, existingTokens);

        return (sameCategory && locationMatches)
                || (sameCategory && similarity >= 0.30)
                || similarity >= 0.45;
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 3 && !STOP_WORDS.contains(t))
                .collect(Collectors.toSet());
    }

    private double jaccardSimilarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        long intersection = a.stream().filter(b::contains).count();
        long union = a.size() + b.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }
}
