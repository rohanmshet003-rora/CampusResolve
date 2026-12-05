package com.campusresolve.ui;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintTimelineEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Displays the timestamped resolution history timeline for a selected complaint.
 */
public class ComplaintTimelineDialog extends JDialog {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public ComplaintTimelineDialog(Frame owner, Complaint complaint, List<ComplaintTimelineEvent> events) {
        super(owner, "Resolution Timeline - Complaint #" + complaint.getDisplayId(), true);
        setSize(540, 440);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG_APP);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("#" + complaint.getDisplayId() + " — " + complaint.getTitle());
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Department: " + complaint.getDepartment().getDisplayName()
                + (complaint.isEscalated() ? "   |   ESCALATED (>48h)" : ""));
        sub.setFont(Theme.FONT_SMALL_BOLD);
        sub.setForeground(complaint.isEscalated() ? Theme.HIGH_FG : Theme.TEXT_SECONDARY);

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        header.add(title);
        header.add(sub);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Theme.BG_CARD);
        listPanel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        if (events.isEmpty()) {
            JLabel empty = new JLabel("No timeline events recorded yet.");
            empty.setFont(Theme.FONT_BODY);
            listPanel.add(empty);
        } else {
            for (ComplaintTimelineEvent ev : events) {
                Theme.RoundedPanel item = new Theme.RoundedPanel(10, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
                item.setLayout(new BorderLayout(0, 4));
                item.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
                item.setMaximumSize(new Dimension(480, 95));
                item.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel topRow = new JPanel(new BorderLayout());
                topRow.setOpaque(false);
                JLabel statusLbl = new JLabel(ev.getStatus().getDisplayName() + "  •  " + ev.getActorName());
                statusLbl.setFont(Theme.FONT_BODY_BOLD);
                statusLbl.setForeground(Theme.statusFg(ev.getStatus()));

                JLabel timeLbl = new JLabel(ev.getCreatedAt().format(FMT));
                timeLbl.setFont(Theme.FONT_SMALL);
                timeLbl.setForeground(Theme.TEXT_MUTED);

                topRow.add(statusLbl, BorderLayout.WEST);
                topRow.add(timeLbl, BorderLayout.EAST);

                JLabel noteLbl = new JLabel("<html>" + (ev.getNote() == null ? "" : ev.getNote()) + "</html>");
                noteLbl.setFont(Theme.FONT_BODY);
                noteLbl.setForeground(Theme.TEXT_PRIMARY);

                item.add(topRow, BorderLayout.NORTH);
                item.add(noteLbl, BorderLayout.CENTER);

                listPanel.add(item);
                listPanel.add(Box.createVerticalStrut(8));
            }
        }

        JButton closeBtn = Theme.createSecondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());

        root.add(header, BorderLayout.NORTH);
        root.add(new JScrollPane(listPanel), BorderLayout.CENTER);
        root.add(closeBtn, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
