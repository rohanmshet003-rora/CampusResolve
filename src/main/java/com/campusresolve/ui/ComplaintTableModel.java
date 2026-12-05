package com.campusresolve.ui;

import com.campusresolve.model.Complaint;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model displaying complaints with department, priority, status, upvotes, and escalation state.
 */
public class ComplaintTableModel extends AbstractTableModel {
    private final boolean includeStudentColumn;
    private List<Complaint> complaints = new ArrayList<>();

    public ComplaintTableModel(boolean includeStudentColumn) {
        this.includeStudentColumn = includeStudentColumn;
    }

    public void setComplaints(List<Complaint> complaints) {
        this.complaints = new ArrayList<>(complaints);
        fireTableDataChanged();
    }

    public Complaint getComplaintAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= complaints.size()) {
            return null;
        }
        return complaints.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return complaints.size();
    }

    @Override
    public int getColumnCount() {
        return includeStudentColumn ? 9 : 8;
    }

    @Override
    public String getColumnName(int column) {
        if (includeStudentColumn) {
            return switch (column) {
                case 0 -> "ID";
                case 1 -> "Student";
                case 2 -> "Title";
                case 3 -> "Department";
                case 4 -> "Location";
                case 5 -> "Priority";
                case 6 -> "Status";
                case 7 -> "Upvotes";
                case 8 -> "Escalation";
                default -> "";
            };
        }
        return switch (column) {
            case 0 -> "ID";
            case 1 -> "Title";
            case 2 -> "Department";
            case 3 -> "Location";
            case 4 -> "Priority";
            case 5 -> "Status";
            case 6 -> "Upvotes";
            case 7 -> "Escalation";
            default -> "";
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Complaint c = complaints.get(rowIndex);
        if (includeStudentColumn) {
            return switch (columnIndex) {
                case 0 -> "#" + c.getDisplayId();
                case 1 -> c.getStudentName();
                case 2 -> c.getTitle();
                case 3 -> c.getDepartment().getDisplayName();
                case 4 -> c.getLocation();
                case 5 -> c.getPriority();
                case 6 -> c.getStatus();
                case 7 -> "\u25B2 " + c.getUpvoteCount();
                case 8 -> c.isEscalated() ? "ESCALATED" : "Normal";
                default -> "";
            };
        }
        return switch (columnIndex) {
            case 0 -> "#" + c.getDisplayId();
            case 1 -> c.getTitle();
            case 2 -> c.getDepartment().getDisplayName();
            case 3 -> c.getLocation();
            case 4 -> c.getPriority();
            case 5 -> c.getStatus();
            case 6 -> "\u25B2 " + c.getUpvoteCount();
            case 7 -> c.isEscalated() ? "ESCALATED" : "Normal";
            default -> "";
        };
    }
}
