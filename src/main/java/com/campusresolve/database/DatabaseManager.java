package com.campusresolve.database;

import com.campusresolve.service.PasswordHasher;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Manages SQLite JDBC connections, idempotent schema migrations, and demo data seeding.
 */
public class DatabaseManager {
    public static final String DEFAULT_DB_URL = "jdbc:sqlite:campus_resolve.db";

    private final String jdbcUrl;

    public DatabaseManager() {
        this(DEFAULT_DB_URL);
    }

    public DatabaseManager(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    /**
     * Opens a new SQLite JDBC connection with foreign keys enabled.
     */
    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return connection;
    }

    /**
     * Initializes tables, applies non-destructive migrations for existing databases,
     * and seeds demo accounts and sample complaints if empty.
     */
    public void initializeDatabase() {
        createTables();
        migrateExistingSchema();
        seedDemoUsersIfEmpty();
        seedSampleComplaintsIfEmpty();
        backfillMissingTimelines();
    }

    private void createTables() {
        String createUsersSql = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    full_name TEXT NOT NULL,
                    email TEXT NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL CHECK(role IN ('STUDENT', 'ADMIN')),
                    identifier TEXT,
                    department_or_office TEXT
                );
                """;

        String createComplaintsSql = """
                CREATE TABLE IF NOT EXISTS complaints (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    category TEXT NOT NULL,
                    department TEXT NOT NULL DEFAULT 'CIVIL_INFRASTRUCTURE',
                    location TEXT NOT NULL,
                    priority TEXT NOT NULL CHECK(priority IN ('HIGH', 'MEDIUM', 'LOW')),
                    status TEXT NOT NULL CHECK(status IN ('PENDING', 'IN_PROGRESS', 'RESOLVED')),
                    upvote_count INTEGER NOT NULL DEFAULT 0,
                    escalated INTEGER NOT NULL DEFAULT 0,
                    admin_remarks TEXT,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL,
                    feedback_rating INTEGER,
                    feedback_comment TEXT,
                    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE
                );
                """;

        String createUpvotesSql = """
                CREATE TABLE IF NOT EXISTS complaint_upvotes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    complaint_id INTEGER NOT NULL,
                    student_id INTEGER NOT NULL,
                    created_at TEXT NOT NULL,
                    UNIQUE(complaint_id, student_id),
                    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
                    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE
                );
                """;

        String createTimelineSql = """
                CREATE TABLE IF NOT EXISTS complaint_timeline (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    complaint_id INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    note TEXT,
                    actor_name TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE
                );
                """;

        String createImagesSql = """
                CREATE TABLE IF NOT EXISTS complaint_images (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    complaint_id INTEGER NOT NULL,
                    evidence_type TEXT NOT NULL CHECK(evidence_type IN ('BEFORE', 'AFTER')),
                    relative_path TEXT NOT NULL,
                    original_name TEXT NOT NULL,
                    uploaded_at TEXT NOT NULL,
                    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE
                );
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createUsersSql);
            stmt.execute(createComplaintsSql);
            stmt.execute(createUpvotesSql);
            stmt.execute(createTimelineSql);
            stmt.execute(createImagesSql);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to initialize SQLite tables", ex);
        }
    }

    private void migrateExistingSchema() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            Set<String> cols = new HashSet<>();
            try (ResultSet rs = stmt.executeQuery("PRAGMA table_info(complaints)")) {
                while (rs.next()) {
                    cols.add(rs.getString("name").toLowerCase());
                }
            }
            if (!cols.contains("department")) {
                stmt.execute("ALTER TABLE complaints ADD COLUMN department TEXT NOT NULL DEFAULT 'CIVIL_INFRASTRUCTURE'");
                stmt.execute("UPDATE complaints SET department = 'IT_NETWORK' WHERE category = 'WIFI'");
                stmt.execute("UPDATE complaints SET department = 'ELECTRICAL' WHERE category = 'ELECTRICITY'");
                stmt.execute("UPDATE complaints SET department = 'SANITATION' WHERE category = 'SANITATION'");
                stmt.execute("UPDATE complaints SET department = 'ACADEMIC_FACILITIES' WHERE category = 'CLASSROOM'");
            }
            if (!cols.contains("upvote_count")) {
                stmt.execute("ALTER TABLE complaints ADD COLUMN upvote_count INTEGER NOT NULL DEFAULT 0");
            }
            if (!cols.contains("escalated")) {
                stmt.execute("ALTER TABLE complaints ADD COLUMN escalated INTEGER NOT NULL DEFAULT 0");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to migrate existing SQLite schema", ex);
        }
    }

    private void seedDemoUsersIfEmpty() {
        String countSql = "SELECT COUNT(*) FROM users";
        String insertSql = """
                INSERT INTO users (username, full_name, email, password_hash, role, identifier, department_or_office)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = getConnection();
             Statement countStmt = conn.createStatement();
             ResultSet rs = countStmt.executeQuery(countSql)) {

            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, "student1");
                ps.setString(2, "Aarav Sharma");
                ps.setString(3, "aarav.sharma@campus.edu");
                ps.setString(4, PasswordHasher.hashPassword("student123"));
                ps.setString(5, "STUDENT");
                ps.setString(6, "24CS101");
                ps.setString(7, "Computer Science");
                ps.addBatch();

                ps.setString(1, "student2");
                ps.setString(2, "Priya Nair");
                ps.setString(3, "priya.nair@campus.edu");
                ps.setString(4, PasswordHasher.hashPassword("student123"));
                ps.setString(5, "STUDENT");
                ps.setString(6, "24EC042");
                ps.setString(7, "Electronics & Comm.");
                ps.addBatch();

                ps.setString(1, "admin");
                ps.setString(2, "Dr. Rajesh Menon");
                ps.setString(3, "admin@campus.edu");
                ps.setString(4, PasswordHasher.hashPassword("admin123"));
                ps.setString(5, "ADMIN");
                ps.setString(6, "ADM-001");
                ps.setString(7, "Campus Facilities Office");
                ps.addBatch();

                ps.executeBatch();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to seed demo users", ex);
        }
    }

    private void seedSampleComplaintsIfEmpty() {
        String countSql = "SELECT COUNT(*) FROM complaints";
        String findStudentSql = "SELECT id FROM users WHERE username = ?";
        String insertSql = """
                INSERT INTO complaints (
                    student_id, title, description, category, department, location, priority, status,
                    upvote_count, escalated, admin_remarks, created_at, updated_at, feedback_rating, feedback_comment
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = getConnection();
             Statement countStmt = conn.createStatement();
             ResultSet rs = countStmt.executeQuery(countSql)) {

            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }

            int student1Id = findUserId(conn, findStudentSql, "student1");
            int student2Id = findUserId(conn, findStudentSql, "student2");
            if (student1Id <= 0 || student2Id <= 0) {
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                addSample(ps, student1Id,
                        "Sparking switchboard in Lab 3",
                        "Electric switchboard near row 4 is sparking when projector is turned on. Urgent safety hazard.",
                        "ELECTRICITY", "ELECTRICAL", "Block B - Lab 3", "HIGH", "IN_PROGRESS",
                        3, 1, "Electrician team dispatched to inspect main breaker.",
                        now.minusHours(54), now.minusHours(5), null, null);

                addSample(ps, student1Id,
                        "Hostel Wi-Fi frequent disconnection",
                        "Wi-Fi keeps dropping every 10 minutes on the 2nd floor, making online lectures difficult.",
                        "WIFI", "IT_NETWORK", "Hostel Block A - 2nd Floor", "MEDIUM", "PENDING",
                        5, 1, null,
                        now.minusHours(52), now.minusHours(52), null, null);

                addSample(ps, student2Id,
                        "Projector bulb dim in LH-204",
                        "The classroom projector display is very dim and blurry during afternoon classes.",
                        "CLASSROOM", "ACADEMIC_FACILITIES", "Academic Block - LH 204", "LOW", "RESOLVED",
                        2, 0, "Replaced projector lamp and recalibrated focus.",
                        now.minusDays(5), now.minusDays(3), 5, "Fixed quickly, display is crystal clear now.");

                addSample(ps, student2Id,
                        "Washroom water overflow near Canteen",
                        "Clogged drain causing water overflow and foul smell outside the ground floor washroom.",
                        "SANITATION", "SANITATION", "Central Canteen - Ground Floor", "HIGH", "PENDING",
                        4, 0, null,
                        now.minusHours(8), now.minusHours(8), null, null);

                addSample(ps, student1Id,
                        "Broken bench near Library entrance",
                        "Wooden seating bench has a loose armrest and cracked plank.",
                        "INFRASTRUCTURE", "CIVIL_INFRASTRUCTURE", "Central Library - Porch", "LOW", "RESOLVED",
                        1, 0, "Bench repaired and varnished by carpentry unit.",
                        now.minusDays(7), now.minusDays(4), 4, "Good repair work.");

                ps.executeBatch();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to seed sample complaints", ex);
        }
    }

    private void backfillMissingTimelines() {
        String missingSql = """
                SELECT c.id, c.status, c.admin_remarks, c.created_at, c.updated_at, u.full_name
                FROM complaints c
                JOIN users u ON c.student_id = u.id
                WHERE NOT EXISTS (SELECT 1 FROM complaint_timeline t WHERE t.complaint_id = c.id)
                """;
        String insertTimelineSql = """
                INSERT INTO complaint_timeline (complaint_id, status, note, actor_name, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement selectPs = conn.prepareStatement(missingSql);
             ResultSet rs = selectPs.executeQuery();
             PreparedStatement insertPs = conn.prepareStatement(insertTimelineSql)) {
            boolean hasRows = false;
            while (rs.next()) {
                hasRows = true;
                int id = rs.getInt("id");
                String status = rs.getString("status");
                String remarks = rs.getString("admin_remarks");
                String createdAt = rs.getString("created_at");
                String updatedAt = rs.getString("updated_at");
                String studentName = rs.getString("full_name");

                insertPs.setInt(1, id);
                insertPs.setString(2, "PENDING");
                insertPs.setString(3, "Complaint registered by student.");
                insertPs.setString(4, studentName);
                insertPs.setString(5, createdAt);
                insertPs.addBatch();

                if (!"PENDING".equalsIgnoreCase(status)) {
                    insertPs.setInt(1, id);
                    insertPs.setString(2, status);
                    insertPs.setString(3, remarks != null && !remarks.isBlank() ? remarks : "Status updated by administrator.");
                    insertPs.setString(4, "Administrator");
                    insertPs.setString(5, updatedAt);
                    insertPs.addBatch();
                }
            }
            if (hasRows) {
                insertPs.executeBatch();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to backfill timeline events", ex);
        }
    }

    private int findUserId(Connection conn, String sql, String username) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id") : -1;
            }
        }
    }

    private void addSample(PreparedStatement ps, int studentId, String title, String description,
                           String category, String department, String location, String priority, String status,
                           int upvoteCount, int escalated, String remarks, LocalDateTime createdAt, LocalDateTime updatedAt,
                           Integer rating, String feedbackComment) throws SQLException {
        ps.setInt(1, studentId);
        ps.setString(2, title);
        ps.setString(3, description);
        ps.setString(4, category);
        ps.setString(5, department);
        ps.setString(6, location);
        ps.setString(7, priority);
        ps.setString(8, status);
        ps.setInt(9, upvoteCount);
        ps.setInt(10, escalated);
        ps.setString(11, remarks);
        ps.setString(12, createdAt.toString());
        ps.setString(13, updatedAt.toString());
        if (rating != null) {
            ps.setInt(14, rating);
        } else {
            ps.setNull(14, java.sql.Types.INTEGER);
        }
        ps.setString(15, feedbackComment);
        ps.addBatch();
    }
}
