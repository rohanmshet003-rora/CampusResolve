package com.campusresolve.model;

/**
 * Distinguishes student-submitted issue photos from admin repair proof photos.
 */
public enum EvidenceType {
    BEFORE("Before (Issue)"),
    AFTER("After (Resolution)");

    private final String displayName;

    EvidenceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
