package com.campusresolve.model;

/**
 * Abstract base class representing a system user.
 * Demonstrates OOP Abstraction and Encapsulation.
 */
public abstract class User {
    private int id;
    private String firebaseUid;
    private String username;
    private String fullName;
    private String email;
    private String passwordHash;
    private Role role;

    protected User(int id, String username, String fullName, String email, String passwordHash, Role role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /**
     * Polymorphic method overridden by subclasses to customize dashboard titles.
     */
    public abstract String getDashboardTitle();

    /**
     * Polymorphic method indicating whether the user can manage all campus complaints.
     */
    public abstract boolean canManageAllComplaints();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
