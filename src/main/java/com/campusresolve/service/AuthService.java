package com.campusresolve.service;

import com.campusresolve.database.UserDao;
import com.campusresolve.firebase.FirebaseAuthClient;
import com.campusresolve.firebase.FirebaseSession;
import com.campusresolve.firebase.FirestoreClient;
import com.campusresolve.firebase.FirestoreComplaintRepository;
import com.campusresolve.model.Administrator;
import com.campusresolve.model.Role;
import com.campusresolve.model.Student;
import com.campusresolve.model.User;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Handles user authentication and student registration via Firebase Authentication + Cloud Firestore
 * (with optional local SQLite DAO mode for isolated offline unit tests).
 */
public class AuthService {
    private final UserDao userDao;
    private final FirebaseAuthClient firebaseAuthClient;
    private final FirestoreClient firestoreClient;
    private final FirestoreComplaintRepository firestoreComplaintRepo;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
        this.firebaseAuthClient = null;
        this.firestoreClient = null;
        this.firestoreComplaintRepo = null;
    }

    public AuthService(FirebaseAuthClient firebaseAuthClient,
                       FirestoreClient firestoreClient,
                       FirestoreComplaintRepository firestoreComplaintRepo) {
        this.userDao = null;
        this.firebaseAuthClient = firebaseAuthClient;
        this.firestoreClient = firestoreClient;
        this.firestoreComplaintRepo = firestoreComplaintRepo;
    }

    public boolean isFirebaseEnabled() {
        return firebaseAuthClient != null && firestoreClient != null;
    }

    /**
     * Authenticates a user by email/username, password, and expected role.
     */
    public User login(String emailOrUsername, String password, Role expectedRole) {
        if (emailOrUsername == null || emailOrUsername.trim().isEmpty()) {
            throw new ValidationException("Email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }

        if (isFirebaseEnabled()) {
            return loginWithFirebase(emailOrUsername.trim(), password, expectedRole);
        }

        Optional<User> userOpt = userDao.findByUsername(emailOrUsername.trim());
        User user = userOpt.orElseThrow(() ->
                new ValidationException("Invalid username or password."));

        if (!PasswordHasher.verifyPassword(password, user.getPasswordHash())) {
            throw new ValidationException("Invalid username or password.");
        }
        if (expectedRole != null && user.getRole() != expectedRole) {
            throw new ValidationException("Account belongs to " + user.getRole().getDisplayName()
                    + " role. Please select the correct login tab.");
        }
        return user;
    }

    private User loginWithFirebase(String emailInput, String password, Role expectedRole) {
        String email = emailInput.contains("@") ? emailInput : emailInput + "@campus.edu";
        FirebaseSession session = firebaseAuthClient.signInWithEmailAndPassword(email, password);

        Map<String, Object> profile = firestoreClient.getDocument("users/" + session.getUid(), session.getIdToken())
                .orElseThrow(() -> new ValidationException(
                        "User profile not found in Firestore (users/" + session.getUid() + ")."));

        String roleStr = String.valueOf(profile.getOrDefault("role", "STUDENT")).trim().toUpperCase();
        Role actualRole;
        try {
            actualRole = Role.valueOf(roleStr);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid user role in Firestore profile: " + roleStr);
        }
        if (expectedRole != null && actualRole != expectedRole) {
            throw new ValidationException("Account belongs to " + actualRole.getDisplayName()
                    + " role. Please select the correct login tab.");
        }

        if (firestoreComplaintRepo != null) {
            firestoreComplaintRepo.setActiveSession(session);
        }

        String username = (String) profile.getOrDefault("username", email);
        String fullName = (String) profile.get("fullName");
        if (fullName == null || fullName.isBlank()) {
            fullName = (String) profile.get("name");
        }
        if (fullName == null || fullName.isBlank()) {
            fullName = username;
        }
        String identifier = (String) profile.getOrDefault("identifier", "");
        String deptOrOffice = (String) profile.getOrDefault("departmentOrOffice", "");

        User user = actualRole == Role.ADMIN
                ? new Administrator(0, username, fullName, session.getEmail(), "", identifier, deptOrOffice)
                : new Student(0, username, fullName, session.getEmail(), "", identifier, deptOrOffice);
        user.setFirebaseUid(session.getUid());
        return user;
    }

    /**
     * Registers a new student account. Security rules strictly enforce role='STUDENT'.
     */
    public Student registerStudent(String username, String fullName, String email,
                                   String password, String rollNumber, String department) {
        String cleanUsername = requireText(username, "Username", 3);
        String cleanFullName = requireText(fullName, "Full Name", 2);
        String cleanEmail = requireText(email, "Email", 5);
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
        String cleanRoll = requireText(rollNumber, "Roll Number", 2);
        String cleanDept = requireText(department, "Department", 2);

        if (isFirebaseEnabled()) {
            FirebaseSession session = firebaseAuthClient.signUpWithEmailAndPassword(cleanEmail, password);
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("uid", session.getUid());
            fields.put("username", cleanUsername);
            fields.put("fullName", cleanFullName);
            fields.put("email", cleanEmail);
            fields.put("role", "STUDENT");
            fields.put("identifier", cleanRoll);
            fields.put("departmentOrOffice", cleanDept);
            fields.put("createdAt", LocalDateTime.now().toString());

            firestoreClient.createDocument("users", session.getUid(), fields, session.getIdToken());
            Student student = new Student(0, cleanUsername, cleanFullName, cleanEmail, "", cleanRoll, cleanDept);
            student.setFirebaseUid(session.getUid());
            return student;
        }

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Username '" + cleanUsername + "' is already taken.");
        }
        String hash = PasswordHasher.hashPassword(password);
        Student student = new Student(0, cleanUsername, cleanFullName, cleanEmail, hash, cleanRoll, cleanDept);
        return userDao.createStudent(student);
    }

    private String requireText(String value, String fieldName, int minLength) {
        if (value == null || value.trim().length() < minLength) {
            throw new ValidationException(fieldName + " must be at least " + minLength + " characters.");
        }
        return value.trim();
    }
}
