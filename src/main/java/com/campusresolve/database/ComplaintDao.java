package com.campusresolve.database;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintImage;
import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.ComplaintTimelineEvent;
import com.campusresolve.model.Department;
import com.campusresolve.model.EvidenceType;
import com.campusresolve.model.Priority;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Complaint, Upvote, Timeline, and Image Evidence persistence.
 */
public class ComplaintDao {
    private final DatabaseManager dbManager;

    public ComplaintDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Inserts a new complaint, assigns its ID, and records the initial PENDING timeline event.
     */
    public Complaint insert(Complaint complaint) {
        String sql = """
                INSERT INTO complaints (
                    student_id, title, description, category, department, location, priority,
                    status, upvote_count, escalated, admin_remarks, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, complaint.getStudentId());
            ps.setString(2, complaint.getTitle());
            ps.setString(3, complaint.getDescription());
            ps.setString(4, complaint.getCategory().name());
            ps.setString(5, complaint.getDepartment().name());
            ps.setString(6, complaint.getLocation());
            ps.setString(7, complaint.getPriority().name());
            ps.setString(8, complaint.getStatus().name());
            ps.setInt(9, complaint.getUpvoteCount());
            ps.setInt(10, complaint.isEscalated() ? 1 : 0);
            ps.setString(11, complaint.getAdminRemarks());
            ps.setString(12, complaint.getCreatedAt().toString());
            ps.setString(13, complaint.getUpdatedAt().toString());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    complaint.setId(keys.getInt(1));
                }
            }

            addTimelineEvent(complaint.getId(), ComplaintStatus.PENDING,
                    "Complaint registered and routed to " + complaint.getDepartment().getDisplayName() + ".",
                    complaint.getStudentName() != null ? complaint.getStudentName() : "Student");

            return complaint;
        } catch (SQLException ex) {
            throw new IllegalStateException("Error inserting complaint", ex);
        }
    }

    public List<Complaint> findAll() {
        String sql = """
                SELECT c.*, u.full_name AS student_name
                FROM complaints c
                JOIN users u ON c.student_id = u.id
                ORDER BY c.created_at DESC
                """;
        List<Complaint> complaints = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                complaints.add(mapRow(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error loading complaints", ex);
        }
        return complaints;
    }

    public List<Complaint> findByStudentId(int studentId) {
        String sql = """
                SELECT c.*, u.full_name AS student_name
                FROM complaints c
                JOIN users u ON c.student_id = u.id
                WHERE c.student_id = ?
                ORDER BY c.created_at DESC
                """;
        List<Complaint> complaints = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    complaints.add(mapRow(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error loading student complaints", ex);
        }
        return complaints;
    }

    public Optional<Complaint> findById(int complaintId) {
        String sql = """
                SELECT c.*, u.full_name AS student_name
                FROM complaints c
                JOIN users u ON c.student_id = u.id
                WHERE c.id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error finding complaint by ID", ex);
        }
        return Optional.empty();
    }

    public void updateStatus(int complaintId, ComplaintStatus status, String adminRemarks, String actorName) {
        String sql = """
                UPDATE complaints
                SET status = ?, admin_remarks = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, adminRemarks);
            ps.setString(3, LocalDateTime.now().toString());
            ps.setInt(4, complaintId);
            ps.executeUpdate();

            String note = (adminRemarks != null && !adminRemarks.isBlank())
                    ? adminRemarks
                    : "Status changed to " + status.getDisplayName();
            addTimelineEvent(complaintId, status, note, actorName);
        } catch (SQLException ex) {
            throw new IllegalStateException("Error updating complaint status", ex);
        }
    }

    public void updateFeedback(int complaintId, int rating, String comment) {
        String sql = """
                UPDATE complaints
                SET feedback_rating = ?, feedback_comment = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rating);
            ps.setString(2, comment);
            ps.setString(3, LocalDateTime.now().toString());
            ps.setInt(4, complaintId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Error saving complaint feedback", ex);
        }
    }

    public boolean hasStudentUpvoted(int complaintId, int studentId) {
        String sql = "SELECT 1 FROM complaint_upvotes WHERE complaint_id = ? AND student_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setInt(2, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error checking upvote status", ex);
        }
    }

    public int addUpvote(int complaintId, int studentId) {
        String insertSql = "INSERT INTO complaint_upvotes (complaint_id, student_id, created_at) VALUES (?, ?, ?)";
        String incSql = "UPDATE complaints SET upvote_count = upvote_count + 1 WHERE id = ?";
        String countSql = "SELECT upvote_count FROM complaints WHERE id = ?";

        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ins = conn.prepareStatement(insertSql);
                 PreparedStatement inc = conn.prepareStatement(incSql);
                 PreparedStatement cnt = conn.prepareStatement(countSql)) {
                ins.setInt(1, complaintId);
                ins.setInt(2, studentId);
                ins.setString(3, LocalDateTime.now().toString());
                ins.executeUpdate();

                inc.setInt(1, complaintId);
                inc.executeUpdate();

                cnt.setInt(1, complaintId);
                int newCount = 0;
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) {
                        newCount = rs.getInt(1);
                    }
                }
                conn.commit();
                return newCount;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error recording upvote", ex);
        }
    }

    public void markEscalated(int complaintId, ComplaintStatus currentStatus) {
        String sql = "UPDATE complaints SET escalated = 1, updated_at = ? WHERE id = ? AND escalated = 0";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, LocalDateTime.now().toString());
            ps.setInt(2, complaintId);
            int updated = ps.executeUpdate();
            if (updated > 0) {
                addTimelineEvent(complaintId, currentStatus,
                        "Auto-escalated: unresolved for more than 48 hours.", "System Escalation");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error escalating complaint", ex);
        }
    }

    public void addTimelineEvent(int complaintId, ComplaintStatus status, String note, String actorName) {
        String sql = """
                INSERT INTO complaint_timeline (complaint_id, status, note, actor_name, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setString(2, status.name());
            ps.setString(3, note);
            ps.setString(4, actorName);
            ps.setString(5, LocalDateTime.now().toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Error adding timeline event", ex);
        }
    }

    public List<ComplaintTimelineEvent> getTimeline(int complaintId) {
        String sql = """
                SELECT * FROM complaint_timeline
                WHERE complaint_id = ?
                ORDER BY created_at ASC, id ASC
                """;
        List<ComplaintTimelineEvent> events = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(new ComplaintTimelineEvent(
                            rs.getInt("id"),
                            rs.getInt("complaint_id"),
                            ComplaintStatus.fromString(rs.getString("status")),
                            rs.getString("note"),
                            rs.getString("actor_name"),
                            LocalDateTime.parse(rs.getString("created_at"))
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error loading complaint timeline", ex);
        }
        return events;
    }

    public ComplaintImage addImage(ComplaintImage image) {
        String sql = """
                INSERT INTO complaint_images (complaint_id, evidence_type, relative_path, original_name, uploaded_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, image.getComplaintId());
            ps.setString(2, image.getEvidenceType().name());
            ps.setString(3, image.getRelativePath());
            ps.setString(4, image.getOriginalFileName());
            ps.setString(5, image.getUploadedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    image.setId(keys.getInt(1));
                }
            }
            return image;
        } catch (SQLException ex) {
            throw new IllegalStateException("Error saving image record", ex);
        }
    }

    public List<ComplaintImage> getImages(int complaintId, EvidenceType type) {
        String sql = """
                SELECT * FROM complaint_images
                WHERE complaint_id = ? AND evidence_type = ?
                ORDER BY id ASC
                """;
        List<ComplaintImage> images = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImageRow(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error loading complaint images", ex);
        }
        return images;
    }

    public Optional<ComplaintImage> findImageById(int imageId) {
        String sql = "SELECT * FROM complaint_images WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapImageRow(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error finding image record", ex);
        }
        return Optional.empty();
    }

    public void updateImagePath(int imageId, String relativePath, String originalName) {
        String sql = "UPDATE complaint_images SET relative_path = ?, original_name = ?, uploaded_at = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, relativePath);
            ps.setString(2, originalName);
            ps.setString(3, LocalDateTime.now().toString());
            ps.setInt(4, imageId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Error updating image record", ex);
        }
    }

    public void deleteImage(int imageId) {
        String sql = "DELETE FROM complaint_images WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, imageId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Error deleting image record", ex);
        }
    }

    private ComplaintImage mapImageRow(ResultSet rs) throws SQLException {
        return new ComplaintImage(
                rs.getInt("id"),
                rs.getInt("complaint_id"),
                EvidenceType.valueOf(rs.getString("evidence_type")),
                rs.getString("relative_path"),
                rs.getString("original_name"),
                LocalDateTime.parse(rs.getString("uploaded_at"))
        );
    }

    private Complaint mapRow(ResultSet rs) throws SQLException {
        int rawRating = rs.getInt("feedback_rating");
        Integer rating = rs.wasNull() ? null : rawRating;

        return new Complaint(
                rs.getInt("id"),
                rs.getInt("student_id"),
                rs.getString("student_name"),
                rs.getString("title"),
                rs.getString("description"),
                ComplaintCategory.fromString(rs.getString("category")),
                Department.fromString(rs.getString("department")),
                rs.getString("location"),
                Priority.fromString(rs.getString("priority")),
                ComplaintStatus.fromString(rs.getString("status")),
                rs.getInt("upvote_count"),
                rs.getInt("escalated") == 1,
                rs.getString("admin_remarks"),
                LocalDateTime.parse(rs.getString("created_at")),
                LocalDateTime.parse(rs.getString("updated_at")),
                rating,
                rs.getString("feedback_comment")
        );
    }
}
