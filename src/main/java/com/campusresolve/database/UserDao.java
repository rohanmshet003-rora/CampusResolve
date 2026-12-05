package com.campusresolve.database;

import com.campusresolve.model.Administrator;
import com.campusresolve.model.Role;
import com.campusresolve.model.Student;
import com.campusresolve.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * Data Access Object for User persistence in SQLite.
 */
public class UserDao {
    private final DatabaseManager dbManager;

    public UserDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Finds a user by username.
     */
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToUser(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error querying user by username", ex);
        }
        return Optional.empty();
    }

    /**
     * Persists a new student user and assigns the generated ID.
     */
    public Student createStudent(Student student) {
        String sql = """
                INSERT INTO users (username, full_name, email, password_hash, role, identifier, department_or_office)
                VALUES (?, ?, ?, ?, 'STUDENT', ?, ?)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, student.getUsername());
            ps.setString(2, student.getFullName());
            ps.setString(3, student.getEmail());
            ps.setString(4, student.getPasswordHash());
            ps.setString(5, student.getRollNumber());
            ps.setString(6, student.getDepartment());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getInt(1));
                }
            }
            return student;
        } catch (SQLException ex) {
            throw new IllegalStateException("Error creating student account", ex);
        }
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String username = rs.getString("username");
        String fullName = rs.getString("full_name");
        String email = rs.getString("email");
        String passwordHash = rs.getString("password_hash");
        Role role = Role.valueOf(rs.getString("role"));
        String identifier = rs.getString("identifier");
        String deptOrOffice = rs.getString("department_or_office");

        if (role == Role.ADMIN) {
            return new Administrator(id, username, fullName, email, passwordHash, identifier, deptOrOffice);
        }
        return new Student(id, username, fullName, email, passwordHash, identifier, deptOrOffice);
    }
}
