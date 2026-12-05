package com.campusresolve.model;

/**
 * Supported campus complaint categories.
 */
public enum ComplaintCategory {
    WIFI("Wi-Fi"),
    ELECTRICITY("Electricity"),
    SANITATION("Sanitation"),
    CLASSROOM("Classroom"),
    INFRASTRUCTURE("Infrastructure");

    private final String displayName;

    ComplaintCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    /**
     * Parses a category from either enum name or display name.
     */
    public static ComplaintCategory fromString(String value) {
        if (value == null) {
            return INFRASTRUCTURE;
        }
        String normalized = value.trim();
        for (ComplaintCategory category : values()) {
            if (category.name().equalsIgnoreCase(normalized)
                    || category.displayName.equalsIgnoreCase(normalized)) {
                return category;
            }
        }
        return INFRASTRUCTURE;
    }
}
