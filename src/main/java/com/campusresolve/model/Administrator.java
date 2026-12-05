package com.campusresolve.model;

/**
 * Represents a campus administrator who manages and resolves complaints.
 * Demonstrates Inheritance and Polymorphism.
 */
public class Administrator extends User {
    private String staffId;
    private String office;

    public Administrator(int id, String username, String fullName, String email,
                         String passwordHash, String staffId, String office) {
        super(id, username, fullName, email, passwordHash, Role.ADMIN);
        this.staffId = staffId;
        this.office = office;
    }

    @Override
    public String getDashboardTitle() {
        return "Administrator Console - " + getFullName();
    }

    @Override
    public boolean canManageAllComplaints() {
        return true;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getOffice() {
        return office;
    }

    public void setOffice(String office) {
        this.office = office;
    }
}
