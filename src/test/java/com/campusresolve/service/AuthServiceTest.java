package com.campusresolve.service;

import com.campusresolve.database.DatabaseManager;
import com.campusresolve.database.UserDao;
import com.campusresolve.model.Role;
import com.campusresolve.model.Student;
import com.campusresolve.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        String dbUrl = "jdbc:sqlite:" + tempDir.resolve("test_auth.db");
        DatabaseManager dbManager = new DatabaseManager(dbUrl);
        dbManager.initializeDatabase();
        authService = new AuthService(new UserDao(dbManager));
    }

    @Test
    void logsInDemoStudentAndAdminPolymorphically() {
        User student = authService.login("student1", "student123", Role.STUDENT);
        assertEquals(Role.STUDENT, student.getRole());
        assertFalse(student.canManageAllComplaints());

        User admin = authService.login("admin", "admin123", Role.ADMIN);
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(admin.canManageAllComplaints());
    }

    @Test
    void rejectsWrongRoleOrWrongPassword() {
        assertThrows(ValidationException.class,
                () -> authService.login("student1", "student123", Role.ADMIN));
        assertThrows(ValidationException.class,
                () -> authService.login("student1", "wrong", Role.STUDENT));
    }

    @Test
    void registersNewStudentAndRejectsDuplicateUsername() {
        Student created = authService.registerStudent(
                "rohan24", "Rohan Verma", "rohan@campus.edu",
                "pass1234", "24ME019", "Mechanical"
        );
        assertTrue(created.getId() > 0);
        assertEquals("Rohan Verma", created.getFullName());

        assertThrows(ValidationException.class, () -> authService.registerStudent(
                "rohan24", "Duplicate", "dup@campus.edu",
                "pass1234", "24ME020", "Mechanical"
        ));
    }
}
