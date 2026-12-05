package com.campusresolve.model;

/**
 * Priority levels for complaints, ordered from highest urgency to lowest.
 */
public enum Priority {
    HIGH("High", 1),
    MEDIUM("Medium", 2),
    LOW("Low", 3);

    private final String displayName;
    private final int sortOrder;

    Priority(String displayName, int sortOrder) {
        this.displayName = displayName;
        this.sortOrder = sortOrder;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static Priority fromString(String value) {
        if (value == null) {
            return LOW;
        }
        String normalized = value.trim();
        for (Priority priority : values()) {
            if (priority.name().equalsIgnoreCase(normalized)
                    || priority.displayName.equalsIgnoreCase(normalized)) {
                return priority;
            }
        }
        return LOW;
    }
}
