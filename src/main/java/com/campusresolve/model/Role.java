package com.campusresolve.model;

/**
 * Defines user roles supported in CampusResolve.
 */
public enum Role {
    STUDENT("Student"),
    ADMIN("Administrator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
