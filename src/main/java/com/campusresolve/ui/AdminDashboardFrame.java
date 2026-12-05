package com.campusresolve.ui;

import com.campusresolve.model.Administrator;
import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.DashboardStats;
import com.campusresolve.model.Priority;
import com.campusresolve.service.AuthService;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Administrator Console with Overview, Category & Donut Charts, Campus Location Heatmap,
 * 48-hour Escalation Queue, Complaint Timeline, and Before/After Resolution Photo Upload.
 */
public class AdminDashboardFrame extends JFrame {
    private static final String VIEW_OVERVIEW = "OVERVIEW";
    private static final String VIEW_MANAGE = "MANAGE";

    private final Administrator admin;
    private final AuthService authService;
    private final ComplaintService complaintService;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContent = new JPanel(cardLayout);

    private final SidebarNavButton navOverview = new SidebarNavButton("Overview & Heatmap");
    private final SidebarNavButton navManage = new SidebarNavButton("Manage Complaints");
    private final SidebarNavButton navEscalated = new SidebarNavButton("Escalated (>48h)");
    private final SidebarNavButton navUrgent = new SidebarNavButton("High-Priority Queue");

    private final StatCard totalCard = new StatCard("Total Complaints", "0", "Click to view all", Theme.PRIMARY);
    private final StatCard pendingCard = new StatCard("Pending", "0", "Click to filter pending", Theme.MEDIUM_FG);
    private final StatCard inProgressCard = new StatCard("In Progress", "0", "Click to filter active", Theme.INFO_FG);
    private final StatCard resolvedCard = new StatCard("Resolved", "0", "Click to view closed", Theme.LOW_FG);
    private final StatCard escalatedCard = new StatCard("Escalated (>48h)", "0", "Click for overdue queue", Theme.HIGH_FG);
    private final StatCard ratingCard = new StatCard("Avg Feedback", "N/A", "Student satisfaction", Theme.PRIMARY_HOVER);

    private final CategoryChartPanel categoryChart = new CategoryChartPanel();
    private final StatusDonutPanel donutPanel = new StatusDonutPanel();
    private final LocationHeatmapPanel heatmapPanel = new LocationHeatmapPanel();
    private final StatusTimelinePanel timelinePanel = new StatusTimelinePanel();

    // Filters
    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JComboBox<String> priorityFilter = new JComboBox<>();
    private final JCheckBox escalatedOnlyCheck = new JCheckBox("Escalated Only");
    private final JCheckBox sortPriorityCheck = new JCheckBox("Priority & Escalation First", true);

    private final ComplaintTableModel tableModel = new ComplaintTableModel(true);
    private final JTable complaintsTable = new JTable(tableModel);

    // Inspector panel
    private final JLabel inspectorTitleLabel = new JLabel("Select a complaint");
    private final JLabel inspectorMetaLabel = new JLabel("Click any row to inspect & update");
    private final JTextArea complaintDetailsArea = new JTextArea(5, 24);
    private final JComboBox<ComplaintStatus> statusCombo = new JComboBox<>(ComplaintStatus.values());
    private final JTextArea remarksArea = new JTextArea(3, 24);
    private final JButton timelineBtn = Theme.createSecondaryButton("Timeline");
    private final JButton evidenceBtn = Theme.createSecondaryButton("Before / After Photos");
    private final JButton updateButton = Theme.createPrimaryButton("Save Update");

    private List<Complaint> allComplaints = List.of();

    public AdminDashboardFrame(Administrator admin, AuthService authService, ComplaintService complaintService) {
        this.admin = admin;
        this.authService = authService;
        this.complaintService = complaintService;

        setTitle("CampusResolve - " + admin.getDashboardTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1240, 780));
        setLocationRelativeTo(null);

        initUi();
        refreshData();
        switchView(VIEW_OVERVIEW);
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_APP);
        root.add(buildSidebar(), BorderLayout.WEST);

        mainContent.setBackground(Theme.BG_APP);
        mainContent.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        mainContent.add(buildOverviewView(), VIEW_OVERVIEW);
        mainContent.add(buildManagementView(), VIEW_MANAGE);

        root.add(mainContent, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(20, 14, 18, 14)
        ));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("CampusResolve");
        brand.setFont(Theme.FONT_BRAND);
        brand.setForeground(Theme.PRIMARY);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel roleTag = new JLabel("Administrator Console");
        roleTag.setFont(Theme.FONT_SMALL);
        roleTag.setForeground(Theme.TEXT_MUTED);
        roleTag.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(brand);
        top.add(Box.createVerticalStrut(2));
        top.add(roleTag);
        top.add(Box.createVerticalStrut(24));

        for (SidebarNavButton btn : new SidebarNavButton[]{navOverview, navManage, navEscalated, navUrgent}) {
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        navOverview.addActionListener(e -> switchView(VIEW_OVERVIEW));
        navManage.addActionListener(e -> {
            resetFilters();
            switchView(VIEW_MANAGE);
        });
        navEscalated.addActionListener(e -> {
            resetFilters();
            escalatedOnlyCheck.setSelected(true);
            switchView(VIEW_MANAGE);
            navManage.setActive(false);
            navEscalated.setActive(true);
        });
        navUrgent.addActionListener(e -> {
            resetFilters();
            priorityFilter.setSelectedItem(Priority.HIGH.getDisplayName());
            switchView(VIEW_MANAGE);
            navManage.setActive(false);
            navUrgent.setActive(true);
        });

        top.add(navOverview);
        top.add(Box.createVerticalStrut(6));
        top.add(navManage);
        top.add(Box.createVerticalStrut(6));
        top.add(navEscalated);
        top.add(Box.createVerticalStrut(6));
        top.add(navUrgent);

        Theme.RoundedPanel profileCard = new Theme.RoundedPanel(12, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
        profileCard.setLayout(new BorderLayout(10, 10));
        profileCard.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel profileTop = new JPanel(new BorderLayout(10, 0));
        profileTop.setOpaque(false);
        profileTop.add(new Theme.AvatarBadge(admin.getFullName()), BorderLayout.WEST);

        JPanel info = new JPanel(new GridLayout(3, 1, 0, 2));
        info.setOpaque(false);
        JLabel nameLbl = new JLabel(admin.getFullName());
        nameLbl.setFont(Theme.FONT_BODY_BOLD);
        nameLbl.setForeground(Theme.TEXT_PRIMARY);
        JLabel staffLbl = new JLabel("Staff ID: " + admin.getStaffId());
        staffLbl.setFont(Theme.FONT_SMALL);
        staffLbl.setForeground(Theme.TEXT_SECONDARY);
        JLabel officeLbl = new JLabel(admin.getOffice());
        officeLbl.setFont(Theme.FONT_SMALL);
        officeLbl.setForeground(Theme.TEXT_MUTED);
        info.add(nameLbl);
        info.add(staffLbl);
        info.add(officeLbl);
        profileTop.add(info, BorderLayout.CENTER);

        JButton logoutBtn = Theme.createSecondaryButton("Sign Out");
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame(authService, complaintService).setVisible(true);
        });

        profileCard.add(profileTop, BorderLayout.CENTER);
        profileCard.add(logoutBtn, BorderLayout.SOUTH);

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(profileCard, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildOverviewView() {
        JPanel view = new JPanel(new BorderLayout(0, 14));
        view.setOpaque(false);

        Theme.GradientBannerPanel header = new Theme.GradientBannerPanel(16);
        header.setLayout(new BorderLayout());
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("Campus Operations & Heatmap Overview");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Monitor escalated (>48h) tickets, department routing, and location hotspots.");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(new Color(0xE0, 0xE7, 0xFF));
        titleBox.add(title);
        titleBox.add(sub);

        JButton openQueueBtn = Theme.createSecondaryButton("Open Complaint Queue");
        openQueueBtn.addActionListener(e -> {
            resetFilters();
            switchView(VIEW_MANAGE);
        });
        header.add(titleBox, BorderLayout.WEST);
        header.add(openQueueBtn, BorderLayout.EAST);

        totalCard.setOnClick(() -> {
            resetFilters();
            switchView(VIEW_MANAGE);
        });
        pendingCard.setOnClick(() -> {
            resetFilters();
            statusFilter.setSelectedItem(ComplaintStatus.PENDING.getDisplayName());
            switchView(VIEW_MANAGE);
        });
        inProgressCard.setOnClick(() -> {
            resetFilters();
            statusFilter.setSelectedItem(ComplaintStatus.IN_PROGRESS.getDisplayName());
            switchView(VIEW_MANAGE);
        });
        resolvedCard.setOnClick(() -> {
            resetFilters();
            statusFilter.setSelectedItem(ComplaintStatus.RESOLVED.getDisplayName());
            switchView(VIEW_MANAGE);
        });
        escalatedCard.setOnClick(() -> {
            resetFilters();
            escalatedOnlyCheck.setSelected(true);
            switchView(VIEW_MANAGE);
        });

        JPanel statsGrid = new JPanel(new GridLayout(2, 3, 12, 12));
        statsGrid.setOpaque(false);
        statsGrid.add(totalCard);
        statsGrid.add(pendingCard);
        statsGrid.add(inProgressCard);
        statsGrid.add(resolvedCard);
        statsGrid.add(escalatedCard);
        statsGrid.add(ratingCard);

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.setOpaque(false);
        topStack.add(header, BorderLayout.NORTH);
        topStack.add(statsGrid, BorderLayout.CENTER);

        JPanel chartsTop = new JPanel(new GridLayout(1, 2, 14, 0));
        chartsTop.setOpaque(false);
        chartsTop.add(categoryChart);
        chartsTop.add(donutPanel);

        JPanel bodyGrid = new JPanel(new BorderLayout(0, 14));
        bodyGrid.setOpaque(false);
        bodyGrid.add(chartsTop, BorderLayout.CENTER);
        bodyGrid.add(heatmapPanel, BorderLayout.SOUTH);

        view.add(topStack, BorderLayout.NORTH);
        view.add(bodyGrid, BorderLayout.CENTER);
        return view;
    }

    private JPanel buildManagementView() {
        JPanel view = new JPanel(new BorderLayout(0, 12));
        view.setOpaque(false);

        JLabel title = new JLabel("Complaint Management");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        Theme.RoundedPanel filterBar = Theme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));

        Theme.styleField(searchField);
        categoryFilter.addItem("All Categories");
        for (ComplaintCategory c : ComplaintCategory.values()) {
            categoryFilter.addItem(c.getDisplayName());
        }
        statusFilter.addItem("All Statuses");
        for (ComplaintStatus s : ComplaintStatus.values()) {
            statusFilter.addItem(s.getDisplayName());
        }
        priorityFilter.addItem("All Priorities");
        for (Priority p : Priority.values()) {
            priorityFilter.addItem(p.getDisplayName());
        }
        Theme.styleComponent(categoryFilter);
        Theme.styleComponent(statusFilter);
        Theme.styleComponent(priorityFilter);

        escalatedOnlyCheck.setOpaque(false);
        escalatedOnlyCheck.setFont(Theme.FONT_BODY_BOLD);
        escalatedOnlyCheck.setForeground(Theme.HIGH_FG);
        sortPriorityCheck.setOpaque(false);
        sortPriorityCheck.setFont(Theme.FONT_BODY);
        JButton resetBtn = Theme.createSecondaryButton("Reset");
        JButton refreshBtn = Theme.createSecondaryButton("Refresh");

        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(categoryFilter);
        filterBar.add(statusFilter);
        filterBar.add(priorityFilter);
        filterBar.add(escalatedOnlyCheck);
        filterBar.add(sortPriorityCheck);
        filterBar.add(resetBtn);
        filterBar.add(refreshBtn);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        categoryFilter.addActionListener(e -> applyFilters());
        statusFilter.addActionListener(e -> applyFilters());
        priorityFilter.addActionListener(e -> applyFilters());
        escalatedOnlyCheck.addActionListener(e -> applyFilters());
        sortPriorityCheck.addActionListener(e -> applyFilters());
        resetBtn.addActionListener(e -> {
            resetFilters();
            applyFilters();
        });
        refreshBtn.addActionListener(e -> refreshData());

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(filterBar, BorderLayout.CENTER);

        styleTable(complaintsTable);
        complaintsTable.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        complaintsTable.getColumnModel().getColumn(6).setCellRenderer(new BadgeCellRenderer());
        complaintsTable.getColumnModel().getColumn(8).setCellRenderer(new BadgeCellRenderer());
        complaintsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateSelectedComplaint();
            }
        });

        JScrollPane tableScroll = new JScrollPane(complaintsTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        tableScroll.getViewport().setBackground(Color.WHITE);

        Theme.RoundedPanel inspector = buildInspectorPanel();

        JPanel split = new JPanel(new BorderLayout(14, 0));
        split.setOpaque(false);
        split.add(tableScroll, BorderLayout.CENTER);
        split.add(inspector, BorderLayout.EAST);

        view.add(top, BorderLayout.NORTH);
        view.add(split, BorderLayout.CENTER);
        return view;
    }

    private Theme.RoundedPanel buildInspectorPanel() {
        Theme.RoundedPanel inspector = Theme.createCardPanel();
        inspector.setPreferredSize(new Dimension(350, 0));
        inspector.setLayout(new BorderLayout(0, 10));

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);
        JPanel titleGroup = new JPanel(new GridLayout(2, 1, 0, 2));
        titleGroup.setOpaque(false);
        inspectorTitleLabel.setFont(Theme.FONT_SUBTITLE);
        inspectorTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        inspectorMetaLabel.setFont(Theme.FONT_SMALL);
        inspectorMetaLabel.setForeground(Theme.TEXT_MUTED);
        titleGroup.add(inspectorTitleLabel);
        titleGroup.add(inspectorMetaLabel);
        header.add(titleGroup, BorderLayout.NORTH);
        header.add(timelinePanel, BorderLayout.SOUTH);

        complaintDetailsArea.setEditable(false);
        complaintDetailsArea.setFont(Theme.FONT_BODY);
        complaintDetailsArea.setLineWrap(true);
        complaintDetailsArea.setWrapStyleWord(true);
        complaintDetailsArea.setBackground(Theme.BG_SUBTLE);
        complaintDetailsArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));

        JPanel quickTools = new JPanel(new GridLayout(1, 2, 8, 0));
        quickTools.setOpaque(false);
        quickTools.setAlignmentX(Component.LEFT_ALIGNMENT);
        quickTools.setMaximumSize(new Dimension(320, 34));
        timelineBtn.setEnabled(false);
        evidenceBtn.setEnabled(false);
        timelineBtn.addActionListener(e -> {
            Complaint sel = tableModel.getComplaintAt(complaintsTable.getSelectedRow());
            if (sel != null) {
                new ComplaintTimelineDialog(this, sel, complaintService.getTimeline(sel)).setVisible(true);
            }
        });
        evidenceBtn.addActionListener(e -> {
            Complaint sel = tableModel.getComplaintAt(complaintsTable.getSelectedRow());
            if (sel != null) {
                new ImageEvidenceDialog(this, sel, admin, complaintService).setVisible(true);
            }
        });
        quickTools.add(timelineBtn);
        quickTools.add(evidenceBtn);

        JLabel statusLbl = new JLabel("Update Status");
        statusLbl.setFont(Theme.FONT_SMALL_BOLD);
        statusLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        Theme.styleComponent(statusCombo);
        statusCombo.setMaximumSize(new Dimension(320, 34));
        statusCombo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel remarksLbl = new JLabel("Resolution Remarks");
        remarksLbl.setFont(Theme.FONT_SMALL_BOLD);
        remarksLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        remarksArea.setFont(Theme.FONT_BODY);
        remarksArea.setLineWrap(true);
        remarksArea.setWrapStyleWord(true);
        remarksArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane remarksScroll = new JScrollPane(remarksArea);
        remarksScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        remarksScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        updateButton.setEnabled(false);
        updateButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        updateButton.setMaximumSize(new Dimension(320, 38));
        updateButton.addActionListener(e -> handleUpdateStatus());

        controls.add(quickTools);
        controls.add(Box.createVerticalStrut(10));
        controls.add(statusLbl);
        controls.add(Box.createVerticalStrut(4));
        controls.add(statusCombo);
        controls.add(Box.createVerticalStrut(8));
        controls.add(remarksLbl);
        controls.add(Box.createVerticalStrut(4));
        controls.add(remarksScroll);
        controls.add(Box.createVerticalStrut(10));
        controls.add(updateButton);

        inspector.add(header, BorderLayout.NORTH);
        inspector.add(new JScrollPane(complaintDetailsArea), BorderLayout.CENTER);
        inspector.add(controls, BorderLayout.SOUTH);
        return inspector;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setFont(Theme.FONT_BODY);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.BORDER_LIGHT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Theme.FONT_SMALL_BOLD);
        table.getTableHeader().setBackground(Theme.BG_SUBTLE);
        table.getTableHeader().setForeground(Theme.TEXT_SECONDARY);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                lbl.setBackground(sel ? Theme.PRIMARY_LIGHT : (r % 2 == 0 ? Color.WHITE : Theme.BG_SUBTLE));
                lbl.setForeground(Theme.TEXT_PRIMARY);
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return lbl;
            }
        });
    }

    private void switchView(String viewName) {
        cardLayout.show(mainContent, viewName);
        navOverview.setActive(VIEW_OVERVIEW.equals(viewName));
        navManage.setActive(VIEW_MANAGE.equals(viewName));
        navEscalated.setActive(false);
        navUrgent.setActive(false);
    }

    private void resetFilters() {
        searchField.setText("");
        categoryFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        priorityFilter.setSelectedIndex(0);
        escalatedOnlyCheck.setSelected(false);
        sortPriorityCheck.setSelected(true);
    }

    private void refreshData() {
        allComplaints = complaintService.getAllComplaints();
        DashboardStats stats = complaintService.computeStats(allComplaints);
        long escalatedCount = allComplaints.stream()
                .filter(c -> c.isEscalated() && c.getStatus() != ComplaintStatus.RESOLVED)
                .count();

        totalCard.setValue(String.valueOf(stats.getTotalCount()));
        pendingCard.setValue(String.valueOf(stats.getPendingCount()));
        inProgressCard.setValue(String.valueOf(stats.getInProgressCount()));
        resolvedCard.setValue(String.valueOf(stats.getResolvedCount()));
        escalatedCard.setValue(String.valueOf(escalatedCount));
        ratingCard.setValue(stats.getAverageRating() > 0
                ? String.format("%.1f / 5", stats.getAverageRating())
                : "N/A");

        categoryChart.setData(complaintService.countByCategory(allComplaints));
        donutPanel.setStats(stats);
        heatmapPanel.setLocationCounts(complaintService.countByLocation(allComplaints));
        applyFilters();
    }

    private void applyFilters() {
        String catStr = (String) categoryFilter.getSelectedItem();
        ComplaintCategory cat = (catStr == null || catStr.startsWith("All"))
                ? null : ComplaintCategory.fromString(catStr);

        String statusStr = (String) statusFilter.getSelectedItem();
        ComplaintStatus status = (statusStr == null || statusStr.startsWith("All"))
                ? null : ComplaintStatus.fromString(statusStr);

        String prioStr = (String) priorityFilter.getSelectedItem();
        Priority prio = (prioStr == null || prioStr.startsWith("All"))
                ? null : Priority.fromString(prioStr);

        List<Complaint> filtered = complaintService.searchAndFilter(
                allComplaints, searchField.getText(), cat, status, prio, sortPriorityCheck.isSelected());

        if (escalatedOnlyCheck.isSelected()) {
            filtered = filtered.stream()
                    .filter(c -> c.isEscalated() && c.getStatus() != ComplaintStatus.RESOLVED)
                    .collect(Collectors.toList());
        }

        tableModel.setComplaints(filtered);
        populateSelectedComplaint();
    }

    private void populateSelectedComplaint() {
        Complaint selected = tableModel.getComplaintAt(complaintsTable.getSelectedRow());
        if (selected == null) {
            inspectorTitleLabel.setText("Select a complaint");
            inspectorMetaLabel.setText("Click any row to inspect & update");
            timelinePanel.setStatus(null);
            complaintDetailsArea.setText("");
            remarksArea.setText("");
            timelineBtn.setEnabled(false);
            evidenceBtn.setEnabled(false);
            updateButton.setEnabled(false);
            return;
        }
        timelinePanel.setStatus(selected.getStatus());
        timelineBtn.setEnabled(true);
        evidenceBtn.setEnabled(true);

        inspectorTitleLabel.setText("Complaint #" + selected.getDisplayId()
                + (selected.isEscalated() ? "  [ESCALATED]" : ""));
        inspectorMetaLabel.setText(selected.getStudentName() + " \u2022 " + selected.getLocation());

        StringBuilder details = new StringBuilder();
        details.append("Title: ").append(selected.getTitle()).append("\n");
        details.append("Department: ").append(selected.getDepartment().getDisplayName()).append("\n");
        details.append("Priority: ").append(selected.getPriority().getDisplayName())
               .append("  |  Upvotes: ").append(selected.getUpvoteCount()).append("\n\n");
        details.append(selected.getDescription());
        if (selected.hasFeedback()) {
            details.append("\n\nStudent Rating: ").append(selected.getFeedbackRating()).append("/5");
            if (selected.getFeedbackComment() != null && !selected.getFeedbackComment().isBlank()) {
                details.append(" — \"").append(selected.getFeedbackComment()).append("\"");
            }
        }
        complaintDetailsArea.setText(details.toString());

        statusCombo.setSelectedItem(selected.getStatus());
        remarksArea.setText(selected.getAdminRemarks() == null ? "" : selected.getAdminRemarks());
        updateButton.setEnabled(true);
    }

    private void handleUpdateStatus() {
        Complaint selected = tableModel.getComplaintAt(complaintsTable.getSelectedRow());
        if (selected == null) {
            return;
        }
        try {
            ComplaintStatus newStatus = (ComplaintStatus) statusCombo.getSelectedItem();
            complaintService.updateComplaintStatus(
                    selected, newStatus, remarksArea.getText(), admin.getFullName());
            JOptionPane.showMessageDialog(this,
                    "Complaint #" + selected.getDisplayId() + " updated to " + newStatus.getDisplayName() + ".",
                    "Status Updated", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }
}
