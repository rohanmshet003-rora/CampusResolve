package com.campusresolve.model;

/**
 * Represents a student who can submit, track, and rate campus complaints.
 * Demonstrates Inheritance and Polymorphism.
 */
public class Student extends User {
    private String rollNumber;
    private String department;

    public Student(int id, String username, String fullName, String email,
                   String passwordHash, String rollNumber, String department) {
        super(id, username, fullName, email, passwordHash, Role.STUDENT);
        this.rollNumber = rollNumber;
        this.department = department;
    }

    @Override
    public String getDashboardTitle() {
        return "Student Portal - " + getFullName();
    }

    @Override
    public boolean canManageAllComplaints() {
        return false;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
