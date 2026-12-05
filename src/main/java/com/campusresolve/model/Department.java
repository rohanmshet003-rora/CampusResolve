package com.campusresolve.model;

/**
 * Campus maintenance and IT departments responsible for resolving complaints.
 */
public enum Department {
    IT_NETWORK("IT & Network Cell"),
    ELECTRICAL("Electrical Maintenance"),
    SANITATION("Housekeeping & Sanitation"),
    ACADEMIC_FACILITIES("Academic & Classroom Facilities"),
    CIVIL_INFRASTRUCTURE("Civil & Infrastructure");

    private final String displayName;

    Department(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static Department fromString(String value) {
        if (value == null) {
            return CIVIL_INFRASTRUCTURE;
        }
        String normalized = value.trim();
        for (Department d : values()) {
            if (d.name().equalsIgnoreCase(normalized) || d.displayName.equalsIgnoreCase(normalized)) {
                return d;
            }
        }
        return CIVIL_INFRASTRUCTURE;
    }
}
