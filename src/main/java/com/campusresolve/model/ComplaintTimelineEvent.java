package com.campusresolve.model;

import java.time.LocalDateTime;

/**
 * Represents a single timestamped event in a complaint's resolution timeline.
 */
public class ComplaintTimelineEvent {
    private int id;
    private int complaintId;
    private ComplaintStatus status;
    private String note;
    private String actorName;
    private LocalDateTime createdAt;

    public ComplaintTimelineEvent(int id, int complaintId, ComplaintStatus status,
                                  String note, String actorName, LocalDateTime createdAt) {
        this.id = id;
        this.complaintId = complaintId;
        this.status = status;
        this.note = note;
        this.actorName = actorName;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getComplaintId() {
        return complaintId;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public String getActorName() {
        return actorName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
