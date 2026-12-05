package com.campusresolve.model;

/**
 * Lifecycle statuses for a campus complaint.
 */
public enum ComplaintStatus {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    private final String displayName;

    ComplaintStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static ComplaintStatus fromString(String value) {
        if (value == null) {
            return PENDING;
        }
        String normalized = value.trim();
        for (ComplaintStatus status : values()) {
            if (status.name().equalsIgnoreCase(normalized)
                    || status.displayName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        return PENDING;
    }
}
