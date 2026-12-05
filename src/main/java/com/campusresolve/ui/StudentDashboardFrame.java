package com.campusresolve.ui;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.DashboardStats;
import com.campusresolve.model.Department;
import com.campusresolve.model.Priority;
import com.campusresolve.model.Student;
import com.campusresolve.service.AuthService;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.ImageStorageService;
import com.campusresolve.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Enhanced Student Portal with Smart Department Preview, Duplicate Detection,
 * Photo Evidence Upload (up to 3 images), Campus Upvoting, Timeline & Before/After Viewers.
 */
public class StudentDashboardFrame extends JFrame {
    private static final String VIEW_OVERVIEW = "OVERVIEW";
    private static final String VIEW_SUBMIT = "SUBMIT";
    private static final String VIEW_TRACK = "TRACK";
    private static final String VIEW_CAMPUS_FEED = "CAMPUS_FEED";

    private final Student student;
    private final AuthService authService;
    private final ComplaintService complaintService;
    private final ImageStorageService imageValidator = new ImageStorageService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContent = new JPanel(cardLayout);

    private final SidebarNavButton navOverview = new SidebarNavButton("Dashboard Overview");
    private final SidebarNavButton navSubmit = new SidebarNavButton("Submit Complaint");
    private final SidebarNavButton navTrack = new SidebarNavButton("My Complaints");
    private final SidebarNavButton navCampus = new SidebarNavButton("Campus Feed & Upvotes");

    private final StatCard totalCard = new StatCard("Total Submitted", "0", "Click to view all", Theme.PRIMARY);
    private final StatCard pendingCard = new StatCard("Pending", "0", "Click to filter pending", Theme.MEDIUM_FG);
    private final StatCard inProgressCard = new StatCard("In Progress", "0", "Click to filter active", Theme.INFO_FG);
    private final StatCard resolvedCard = new StatCard("Resolved", "0", "Click to rate resolved", Theme.LOW_FG);
    private final CategoryChartPanel categoryChart = new CategoryChartPanel();
    private final StatusDonutPanel donutPanel = new StatusDonutPanel();
    private final LocationHeatmapPanel heatmapPanel = new LocationHeatmapPanel();

    // Submission form fields
    private final JTextField titleField = new JTextField();
    private final JComboBox<ComplaintCategory> categoryCombo = new JComboBox<>(ComplaintCategory.values());
    private final JTextField locationField = new JTextField();
    private final JTextArea descriptionArea = new JTextArea(5, 30);
    private final JLabel charCountLabel = new JLabel("0 characters (min 10)");
    private final JLabel suggestedPriorityBadge = new JLabel("Low");
    private final JLabel assignedDeptBadge = new JLabel("IT & Network Cell");
    private final JComboBox<Priority> priorityOverrideCombo = new JComboBox<>();

    // Duplicate warning & photo evidence strip
    private final Theme.RoundedPanel duplicateBanner = new Theme.RoundedPanel(10, Theme.MEDIUM_BG, Theme.MEDIUM_FG);
    private final JLabel duplicateLabel = new JLabel(" ");
    private final JButton upvoteDuplicateBtn = Theme.createSecondaryButton("Upvote Existing");
    private Complaint topDuplicateCandidate;

    private final List<Path> pendingPhotos = new ArrayList<>();
    private final JPanel photoPreviewStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));

    // My Complaints view
    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> filterCategoryCombo = new JComboBox<>();
    private final JComboBox<String> filterStatusCombo = new JComboBox<>();
    private final JCheckBox sortByPriorityCheck = new JCheckBox("Priority & Escalation First", true);
    private final ComplaintTableModel myTableModel = new ComplaintTableModel(false);
    private final JTable myComplaintsTable = new JTable(myTableModel);

    private final StatusTimelinePanel timelinePanel = new StatusTimelinePanel();
    private final JTextArea detailTextArea = new JTextArea(4, 30);
    private final JButton viewTimelineBtn = Theme.createSecondaryButton("View Timeline");
    private final JButton viewPhotosBtn = Theme.createSecondaryButton("Before / After Photos");
    private final JButton feedbackButton = Theme.createPrimaryButton("Rate Resolution");

    // Campus Feed view
    private final JTextField campusSearchField = new JTextField(16);
    private final ComplaintTableModel campusTableModel = new ComplaintTableModel(true);
    private final JTable campusTable = new JTable(campusTableModel);
    private final JButton campusUpvoteBtn = Theme.createPrimaryButton("\u25B2 Upvote Selected");
    private final JButton campusPhotosBtn = Theme.createSecondaryButton("Before / After Photos");
    private final JButton campusTimelineBtn = Theme.createSecondaryButton("View Timeline");

    private List<Complaint> studentComplaints = List.of();
    private List<Complaint> allCampusComplaints = List.of();

    public StudentDashboardFrame(Student student, AuthService authService, ComplaintService complaintService) {
        this.student = student;
        this.authService = authService;
        this.complaintService = complaintService;

        setTitle("CampusResolve - " + student.getDashboardTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 770));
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
        mainContent.add(buildSubmitView(), VIEW_SUBMIT);
        mainContent.add(buildTrackingView(), VIEW_TRACK);
        mainContent.add(buildCampusFeedView(), VIEW_CAMPUS_FEED);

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

        JLabel roleTag = new JLabel("Student Portal");
        roleTag.setFont(Theme.FONT_SMALL);
        roleTag.setForeground(Theme.TEXT_MUTED);
        roleTag.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(brand);
        top.add(Box.createVerticalStrut(2));
        top.add(roleTag);
        top.add(Box.createVerticalStrut(24));

        navOverview.setAlignmentX(Component.LEFT_ALIGNMENT);
        navSubmit.setAlignmentX(Component.LEFT_ALIGNMENT);
        navTrack.setAlignmentX(Component.LEFT_ALIGNMENT);
        navCampus.setAlignmentX(Component.LEFT_ALIGNMENT);

        navOverview.addActionListener(e -> switchView(VIEW_OVERVIEW));
        navSubmit.addActionListener(e -> switchView(VIEW_SUBMIT));
        navTrack.addActionListener(e -> switchView(VIEW_TRACK));
        navCampus.addActionListener(e -> switchView(VIEW_CAMPUS_FEED));

        top.add(navOverview);
        top.add(Box.createVerticalStrut(6));
        top.add(navSubmit);
        top.add(Box.createVerticalStrut(6));
        top.add(navTrack);
        top.add(Box.createVerticalStrut(6));
        top.add(navCampus);

        Theme.RoundedPanel profileCard = new Theme.RoundedPanel(12, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
        profileCard.setLayout(new BorderLayout(10, 10));
        profileCard.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel profileTop = new JPanel(new BorderLayout(10, 0));
        profileTop.setOpaque(false);
        profileTop.add(new Theme.AvatarBadge(student.getFullName()), BorderLayout.WEST);

        JPanel info = new JPanel(new GridLayout(3, 1, 0, 2));
        info.setOpaque(false);
        JLabel nameLbl = new JLabel(student.getFullName());
        nameLbl.setFont(Theme.FONT_BODY_BOLD);
        nameLbl.setForeground(Theme.TEXT_PRIMARY);
        JLabel rollLbl = new JLabel("Roll: " + student.getRollNumber());
        rollLbl.setFont(Theme.FONT_SMALL);
        rollLbl.setForeground(Theme.TEXT_SECONDARY);
        JLabel deptLbl = new JLabel(student.getDepartment());
        deptLbl.setFont(Theme.FONT_SMALL);
        deptLbl.setForeground(Theme.TEXT_MUTED);
        info.add(nameLbl);
        info.add(rollLbl);
        info.add(deptLbl);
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
        JPanel view = new JPanel(new BorderLayout(0, 16));
        view.setOpaque(false);

        Theme.GradientBannerPanel header = new Theme.GradientBannerPanel(16);
        header.setLayout(new BorderLayout());
        JLabel title = new JLabel("Welcome back, " + student.getFullName());
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Raise issues with photo evidence, upvote existing tickets, or track campus hotspots.");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(new Color(0xE0, 0xE7, 0xFF));

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBox.setOpaque(false);
        titleBox.add(title);
        titleBox.add(sub);

        JButton newComplaintBtn = Theme.createSecondaryButton("+ New Complaint");
        newComplaintBtn.addActionListener(e -> switchView(VIEW_SUBMIT));

        header.add(titleBox, BorderLayout.WEST);
        header.add(newComplaintBtn, BorderLayout.EAST);

        totalCard.setOnClick(() -> jumpToFilteredStatus("All Statuses"));
        pendingCard.setOnClick(() -> jumpToFilteredStatus(ComplaintStatus.PENDING.getDisplayName()));
        inProgressCard.setOnClick(() -> jumpToFilteredStatus(ComplaintStatus.IN_PROGRESS.getDisplayName()));
        resolvedCard.setOnClick(() -> jumpToFilteredStatus(ComplaintStatus.RESOLVED.getDisplayName()));

        JPanel statsRow = new JPanel(new GridLayout(1, 4, 14, 0));
        statsRow.setOpaque(false);
        statsRow.add(totalCard);
        statsRow.add(pendingCard);
        statsRow.add(inProgressCard);
        statsRow.add(resolvedCard);

        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 14, 0));
        chartsRow.setOpaque(false);
        chartsRow.add(categoryChart);
        chartsRow.add(donutPanel);

        JPanel visualStack = new JPanel(new GridLayout(2, 1, 0, 14));
        visualStack.setOpaque(false);
        visualStack.add(chartsRow);
        visualStack.add(heatmapPanel);

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.setOpaque(false);
        topStack.add(header, BorderLayout.NORTH);
        topStack.add(statsRow, BorderLayout.CENTER);

        view.add(topStack, BorderLayout.NORTH);
        view.add(visualStack, BorderLayout.CENTER);
        return view;
    }

    private JPanel buildSubmitView() {
        JPanel view = new JPanel(new BorderLayout(0, 12));
        view.setOpaque(false);

        JLabel title = new JLabel("Submit a New Complaint");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        view.add(title, BorderLayout.NORTH);

        Theme.RoundedPanel card = Theme.createCardPanel();
        card.setLayout(new GridBagLayout());

        Theme.styleField(titleField);
        Theme.styleField(locationField);
        Theme.styleComponent(categoryCombo);

        descriptionArea.setFont(Theme.FONT_BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));

        charCountLabel.setFont(Theme.FONT_SMALL);
        charCountLabel.setForeground(Theme.TEXT_MUTED);

        priorityOverrideCombo.addItem(null);
        for (Priority p : Priority.values()) {
            priorityOverrideCombo.addItem(p);
        }
        Theme.styleComponent(priorityOverrideCombo);
        priorityOverrideCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel lbl = new JLabel(value == null ? "Use Auto-Suggested Priority" : value.getDisplayName());
            lbl.setFont(Theme.FONT_BODY);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            return lbl;
        });

        suggestedPriorityBadge.setOpaque(true);
        suggestedPriorityBadge.setFont(Theme.FONT_SMALL_BOLD);
        suggestedPriorityBadge.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        assignedDeptBadge.setOpaque(true);
        assignedDeptBadge.setBackground(Theme.INFO_BG);
        assignedDeptBadge.setForeground(Theme.INFO_FG);
        assignedDeptBadge.setFont(Theme.FONT_SMALL_BOLD);
        assignedDeptBadge.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        // Duplicate warning banner
        duplicateBanner.setLayout(new BorderLayout(10, 0));
        duplicateBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        duplicateBanner.setVisible(false);
        duplicateLabel.setFont(Theme.FONT_SMALL_BOLD);
        duplicateLabel.setForeground(Theme.MEDIUM_FG);
        upvoteDuplicateBtn.addActionListener(e -> handleUpvoteDuplicate());
        duplicateBanner.add(duplicateLabel, BorderLayout.CENTER);
        duplicateBanner.add(upvoteDuplicateBtn, BorderLayout.EAST);

        updateLiveSuggestions();

        DocumentListener liveListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onFormChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onFormChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onFormChanged(); }
        };
        titleField.getDocument().addDocumentListener(liveListener);
        locationField.getDocument().addDocumentListener(liveListener);
        descriptionArea.getDocument().addDocumentListener(liveListener);
        categoryCombo.addActionListener(e -> updateLiveSuggestions());

        // Photo evidence strip
        JPanel photoSection = new JPanel(new BorderLayout(0, 6));
        photoSection.setOpaque(false);
        JPanel photoToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        photoToolbar.setOpaque(false);
        JButton attachBtn = Theme.createSecondaryButton("Attach Photo (JPG/PNG, <=5MB)");
        attachBtn.addActionListener(e -> handleAttachPendingPhoto());
        JLabel photoHint = new JLabel("Up to 3 issue photos");
        photoHint.setFont(Theme.FONT_SMALL);
        photoHint.setForeground(Theme.TEXT_MUTED);
        photoToolbar.add(attachBtn);
        photoToolbar.add(photoHint);

        photoPreviewStrip.setBackground(Theme.BG_SUBTLE);
        photoPreviewStrip.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        photoPreviewStrip.setPreferredSize(new Dimension(480, 96));
        refreshPendingPhotoStrip();

        photoSection.add(photoToolbar, BorderLayout.NORTH);
        photoSection.add(photoPreviewStrip, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        addFormRow(card, gbc, 0, "Complaint Title *", titleField);
        addFormRow(card, gbc, 1, "Category *", categoryCombo);
        addFormRow(card, gbc, 2, "Location / Building *", locationField);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.2;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel descLbl = new JLabel("Description *");
        descLbl.setFont(Theme.FONT_BODY_BOLD);
        descLbl.setForeground(Theme.TEXT_PRIMARY);
        card.add(descLbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.8;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        JPanel descWrapper = new JPanel(new BorderLayout(0, 4));
        descWrapper.setOpaque(false);
        descWrapper.add(descScroll, BorderLayout.CENTER);
        descWrapper.add(charCountLabel, BorderLayout.SOUTH);
        card.add(descWrapper, gbc);

        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JPanel smartRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        smartRow.setOpaque(false);
        smartRow.add(new JLabel("Priority:"));
        smartRow.add(suggestedPriorityBadge);
        smartRow.add(new JLabel("Assigned Dept:"));
        smartRow.add(assignedDeptBadge);
        smartRow.add(priorityOverrideCombo);
        addFormRow(card, gbc, 4, "Smart Routing", smartRow);
        addFormRow(card, gbc, 5, "Photo Evidence", photoSection);

        gbc.gridx = 1;
        gbc.gridy = 6;
        card.add(duplicateBanner, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton clearBtn = Theme.createSecondaryButton("Clear");
        clearBtn.addActionListener(e -> clearSubmissionForm());
        JButton submitBtn = Theme.createPrimaryButton("Submit Complaint");
        submitBtn.addActionListener(e -> handleSubmitComplaint());
        actions.add(clearBtn);
        actions.add(submitBtn);

        gbc.gridx = 1;
        gbc.gridy = 7;
        card.add(actions, gbc);

        view.add(card, BorderLayout.CENTER);
        return view;
    }

    private JPanel buildTrackingView() {
        JPanel view = new JPanel(new BorderLayout(0, 12));
        view.setOpaque(false);

        JLabel title = new JLabel("My Complaints");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        Theme.RoundedPanel filterBar = Theme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));

        Theme.styleField(searchField);
        filterCategoryCombo.addItem("All Categories");
        for (ComplaintCategory c : ComplaintCategory.values()) {
            filterCategoryCombo.addItem(c.getDisplayName());
        }
        filterStatusCombo.addItem("All Statuses");
        for (ComplaintStatus s : ComplaintStatus.values()) {
            filterStatusCombo.addItem(s.getDisplayName());
        }
        Theme.styleComponent(filterCategoryCombo);
        Theme.styleComponent(filterStatusCombo);

        sortByPriorityCheck.setOpaque(false);
        sortByPriorityCheck.setFont(Theme.FONT_BODY);
        JButton refreshBtn = Theme.createSecondaryButton("Refresh");

        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(filterCategoryCombo);
        filterBar.add(filterStatusCombo);
        filterBar.add(sortByPriorityCheck);
        filterBar.add(refreshBtn);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        filterCategoryCombo.addActionListener(e -> applyFilters());
        filterStatusCombo.addActionListener(e -> applyFilters());
        sortByPriorityCheck.addActionListener(e -> applyFilters());
        refreshBtn.addActionListener(e -> refreshData());

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(filterBar, BorderLayout.CENTER);

        styleTable(myComplaintsTable);
        myComplaintsTable.getColumnModel().getColumn(4).setCellRenderer(new BadgeCellRenderer());
        myComplaintsTable.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        myComplaintsTable.getColumnModel().getColumn(7).setCellRenderer(new BadgeCellRenderer());
        myComplaintsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedComplaintDetails();
            }
        });

        JScrollPane tableScroll = new JScrollPane(myComplaintsTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        tableScroll.getViewport().setBackground(Color.WHITE);

        Theme.RoundedPanel detailCard = Theme.createCardPanel();
        detailCard.setLayout(new BorderLayout(12, 8));

        detailTextArea.setEditable(false);
        detailTextArea.setFont(Theme.FONT_BODY);
        detailTextArea.setLineWrap(true);
        detailTextArea.setWrapStyleWord(true);
        detailTextArea.setBackground(Theme.BG_SUBTLE);
        detailTextArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        detailTextArea.setText("Select a complaint above to view details, timeline history, and before/after photos.");

        viewTimelineBtn.setEnabled(false);
        viewPhotosBtn.setEnabled(false);
        feedbackButton.setEnabled(false);

        viewTimelineBtn.addActionListener(e -> {
            Complaint c = myTableModel.getComplaintAt(myComplaintsTable.getSelectedRow());
            if (c != null) {
                new ComplaintTimelineDialog(this, c, complaintService.getTimeline(c)).setVisible(true);
            }
        });
        viewPhotosBtn.addActionListener(e -> {
            Complaint c = myTableModel.getComplaintAt(myComplaintsTable.getSelectedRow());
            if (c != null) {
                new ImageEvidenceDialog(this, c, student, complaintService).setVisible(true);
            }
        });
        feedbackButton.addActionListener(e -> openFeedbackDialog());

        JPanel detailActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        detailActions.setOpaque(false);
        detailActions.add(viewTimelineBtn);
        detailActions.add(viewPhotosBtn);
        detailActions.add(feedbackButton);

        JPanel detailHeader = new JPanel(new BorderLayout());
        detailHeader.setOpaque(false);
        JLabel detTitle = new JLabel("Complaint Details, Timeline & Evidence");
        detTitle.setFont(Theme.FONT_SECTION);
        detTitle.setForeground(Theme.TEXT_PRIMARY);
        detailHeader.add(detTitle, BorderLayout.WEST);
        detailHeader.add(detailActions, BorderLayout.EAST);

        detailCard.add(detailHeader, BorderLayout.NORTH);
        detailCard.add(new JScrollPane(detailTextArea), BorderLayout.CENTER);
        detailCard.add(timelinePanel, BorderLayout.SOUTH);

        view.add(top, BorderLayout.NORTH);
        view.add(tableScroll, BorderLayout.CENTER);
        view.add(detailCard, BorderLayout.SOUTH);
        return view;
    }

    private JPanel buildCampusFeedView() {
        JPanel view = new JPanel(new BorderLayout(0, 12));
        view.setOpaque(false);

        JLabel title = new JLabel("Campus Complaint Feed & Upvoting");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        Theme.RoundedPanel toolbar = Theme.createCardPanel();
        toolbar.setLayout(new BorderLayout(10, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        left.setOpaque(false);
        Theme.styleField(campusSearchField);
        campusSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyCampusFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyCampusFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyCampusFilters(); }
        });
        left.add(new JLabel("Search Campus Issues:"));
        left.add(campusSearchField);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        right.setOpaque(false);
        campusUpvoteBtn.setEnabled(false);
        campusPhotosBtn.setEnabled(false);
        campusTimelineBtn.setEnabled(false);

        campusUpvoteBtn.addActionListener(e -> handleCampusUpvote());
        campusTimelineBtn.addActionListener(e -> {
            Complaint c = campusTableModel.getComplaintAt(campusTable.getSelectedRow());
            if (c != null) {
                new ComplaintTimelineDialog(this, c, complaintService.getTimeline(c)).setVisible(true);
            }
        });
        campusPhotosBtn.addActionListener(e -> {
            Complaint c = campusTableModel.getComplaintAt(campusTable.getSelectedRow());
            if (c != null) {
                new ImageEvidenceDialog(this, c, student, complaintService).setVisible(true);
            }
        });

        right.add(campusTimelineBtn);
        right.add(campusPhotosBtn);
        right.add(campusUpvoteBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.CENTER);

        styleTable(campusTable);
        campusTable.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        campusTable.getColumnModel().getColumn(6).setCellRenderer(new BadgeCellRenderer());
        campusTable.getColumnModel().getColumn(8).setCellRenderer(new BadgeCellRenderer());
        campusTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateCampusFeedButtons();
            }
        });

        JScrollPane scroll = new JScrollPane(campusTable);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
        scroll.getViewport().setBackground(Color.WHITE);

        view.add(top, BorderLayout.NORTH);
        view.add(scroll, BorderLayout.CENTER);
        return view;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(36);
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

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.2;
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY_BOLD);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.8;
        panel.add(comp, gbc);
    }

    private void switchView(String viewName) {
        cardLayout.show(mainContent, viewName);
        navOverview.setActive(VIEW_OVERVIEW.equals(viewName));
        navSubmit.setActive(VIEW_SUBMIT.equals(viewName));
        navTrack.setActive(VIEW_TRACK.equals(viewName));
        navCampus.setActive(VIEW_CAMPUS_FEED.equals(viewName));
    }

    private void jumpToFilteredStatus(String statusDisplay) {
        filterStatusCombo.setSelectedItem(statusDisplay);
        switchView(VIEW_TRACK);
    }

    private void onFormChanged() {
        charCountLabel.setText(descriptionArea.getText().length() + " characters (min 10)");
        updateLiveSuggestions();
    }

    private void updateLiveSuggestions() {
        ComplaintCategory cat = (ComplaintCategory) categoryCombo.getSelectedItem();
        Priority suggested = complaintService.suggestPriority(titleField.getText(), descriptionArea.getText(), cat);
        suggestedPriorityBadge.setText(suggested.getDisplayName());
        suggestedPriorityBadge.setBackground(Theme.priorityBg(suggested));
        suggestedPriorityBadge.setForeground(Theme.priorityFg(suggested));

        Department dept = complaintService.suggestDepartment(titleField.getText(), descriptionArea.getText(), cat);
        assignedDeptBadge.setText(dept.getDisplayName());

        List<Complaint> duplicates = complaintService.findPotentialDuplicates(
                titleField.getText(), descriptionArea.getText(), cat, locationField.getText());
        if (duplicates.isEmpty()) {
            topDuplicateCandidate = null;
            duplicateBanner.setVisible(false);
        } else {
            topDuplicateCandidate = duplicates.get(0);
            duplicateLabel.setText("Similar open ticket found: #" + topDuplicateCandidate.getDisplayId()
                    + " \"" + topDuplicateCandidate.getTitle() + "\" at " + topDuplicateCandidate.getLocation()
                    + " (" + topDuplicateCandidate.getUpvoteCount() + " upvotes)");
            upvoteDuplicateBtn.setText("Upvote #" + topDuplicateCandidate.getDisplayId() + " Instead");
            duplicateBanner.setVisible(true);
        }
    }

    private void handleUpvoteDuplicate() {
        if (topDuplicateCandidate == null) {
            return;
        }
        try {
            int newCount = complaintService.upvoteComplaint(topDuplicateCandidate, student);
            JOptionPane.showMessageDialog(this,
                    "Upvoted complaint #" + topDuplicateCandidate.getDisplayId() + "! Total upvotes: " + newCount,
                    "Upvote Recorded", JOptionPane.INFORMATION_MESSAGE);
            clearSubmissionForm();
            refreshData();
            switchView(VIEW_CAMPUS_FEED);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Upvote Notice", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleAttachPendingPhoto() {
        if (pendingPhotos.size() >= ImageStorageService.MAX_IMAGES_PER_TYPE) {
            JOptionPane.showMessageDialog(this,
                    "Maximum 3 photos can be attached per complaint.",
                    "Limit Reached", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Path chosen = chooseImageFile();
        if (chosen == null) {
            return;
        }
        try {
            imageValidator.validateImageFile(chosen);
            pendingPhotos.add(chosen);
            refreshPendingPhotoStrip();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Image", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void refreshPendingPhotoStrip() {
        photoPreviewStrip.removeAll();
        if (pendingPhotos.isEmpty()) {
            JLabel empty = new JLabel("No photos attached yet (optional, max 3).");
            empty.setFont(Theme.FONT_SMALL);
            empty.setForeground(Theme.TEXT_MUTED);
            photoPreviewStrip.add(empty);
        } else {
            for (int i = 0; i < pendingPhotos.size(); i++) {
                final int idx = i;
                Path path = pendingPhotos.get(i);
                JPanel thumbBox = new JPanel(new BorderLayout(4, 2));
                thumbBox.setBackground(Color.WHITE);
                thumbBox.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));

                ImageIcon raw = new ImageIcon(path.toAbsolutePath().toString());
                Image scaled = raw.getImage().getScaledInstance(64, 54, Image.SCALE_SMOOTH);
                JLabel imgLbl = new JLabel(new ImageIcon(scaled));

                JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 0));
                btns.setOpaque(false);
                JButton repBtn = new JButton("Replace");
                repBtn.setFont(Theme.FONT_SMALL);
                repBtn.addActionListener(e -> {
                    Path next = chooseImageFile();
                    if (next != null) {
                        try {
                            imageValidator.validateImageFile(next);
                            pendingPhotos.set(idx, next);
                            refreshPendingPhotoStrip();
                        } catch (ValidationException ex) {
                            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Image", JOptionPane.WARNING_MESSAGE);
                        }
                    }
                });
                JButton remBtn = new JButton("X");
                remBtn.setFont(Theme.FONT_SMALL_BOLD);
                remBtn.addActionListener(e -> {
                    pendingPhotos.remove(idx);
                    refreshPendingPhotoStrip();
                });
                btns.add(repBtn);
                btns.add(remBtn);

                thumbBox.add(imgLbl, BorderLayout.CENTER);
                thumbBox.add(btns, BorderLayout.SOUTH);
                photoPreviewStrip.add(thumbBox);
            }
        }
        photoPreviewStrip.revalidate();
        photoPreviewStrip.repaint();
    }

    private Path chooseImageFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Issue Photo (JPG, JPEG, PNG - Max 5 MB)");
        chooser.setFileFilter(new FileNameExtensionFilter("Images (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
        return chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION
                ? chooser.getSelectedFile().toPath() : null;
    }

    private void handleSubmitComplaint() {
        try {
            Complaint created = complaintService.submitComplaint(
                    student,
                    titleField.getText(),
                    descriptionArea.getText(),
                    (ComplaintCategory) categoryCombo.getSelectedItem(),
                    locationField.getText(),
                    (Priority) priorityOverrideCombo.getSelectedItem(),
                    pendingPhotos
            );
            JOptionPane.showMessageDialog(this,
                    "Complaint #" + created.getDisplayId() + " registered!\n"
                            + "Priority: " + created.getPriority().getDisplayName()
                            + "  |  Department: " + created.getDepartment().getDisplayName(),
                    "Complaint Submitted", JOptionPane.INFORMATION_MESSAGE);
            clearSubmissionForm();
            refreshData();
            switchView(VIEW_TRACK);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void clearSubmissionForm() {
        titleField.setText("");
        locationField.setText("");
        descriptionArea.setText("");
        categoryCombo.setSelectedIndex(0);
        priorityOverrideCombo.setSelectedIndex(0);
        pendingPhotos.clear();
        refreshPendingPhotoStrip();
        onFormChanged();
    }

    private void refreshData() {
        studentComplaints = complaintService.getComplaintsForStudent(student);
        allCampusComplaints = complaintService.getAllComplaints();

        DashboardStats stats = complaintService.computeStats(studentComplaints);
        totalCard.setValue(String.valueOf(stats.getTotalCount()));
        pendingCard.setValue(String.valueOf(stats.getPendingCount()));
        inProgressCard.setValue(String.valueOf(stats.getInProgressCount()));
        resolvedCard.setValue(String.valueOf(stats.getResolvedCount()));

        categoryChart.setData(complaintService.countByCategory(allCampusComplaints));
        donutPanel.setStats(stats);
        heatmapPanel.setLocationCounts(complaintService.countByLocation(allCampusComplaints));

        applyFilters();
        applyCampusFilters();
    }

    private void applyFilters() {
        String selectedCategory = (String) filterCategoryCombo.getSelectedItem();
        ComplaintCategory cat = (selectedCategory == null || selectedCategory.startsWith("All"))
                ? null : ComplaintCategory.fromString(selectedCategory);

        String selectedStatus = (String) filterStatusCombo.getSelectedItem();
        ComplaintStatus status = (selectedStatus == null || selectedStatus.startsWith("All"))
                ? null : ComplaintStatus.fromString(selectedStatus);

        List<Complaint> filtered = complaintService.searchAndFilter(
                studentComplaints,
                searchField.getText(),
                cat,
                status,
                null,
                sortByPriorityCheck.isSelected()
        );
        myTableModel.setComplaints(filtered);
        updateSelectedComplaintDetails();
    }

    private void applyCampusFilters() {
        List<Complaint> filtered = complaintService.searchAndFilter(
                allCampusComplaints,
                campusSearchField.getText(),
                null, null, null, true
        );
        campusTableModel.setComplaints(filtered);
        updateCampusFeedButtons();
    }

    private void updateCampusFeedButtons() {
        Complaint selected = campusTableModel.getComplaintAt(campusTable.getSelectedRow());
        if (selected == null) {
            campusUpvoteBtn.setEnabled(false);
            campusPhotosBtn.setEnabled(false);
            campusTimelineBtn.setEnabled(false);
            return;
        }
        boolean own = !complaintService.isFirebaseEnabled() || java.util.Objects.equals(selected.getStudentUid(), student.getFirebaseUid());
        campusPhotosBtn.setEnabled(own);
        campusTimelineBtn.setEnabled(own);
        boolean alreadyVoted = complaintService.hasStudentUpvoted(selected, student);
        boolean resolved = selected.getStatus() == ComplaintStatus.RESOLVED;
        campusUpvoteBtn.setEnabled(!alreadyVoted && !resolved);
        campusUpvoteBtn.setText(alreadyVoted
                ? "Upvoted (" + selected.getUpvoteCount() + ")"
                : "\u25B2 Upvote (" + selected.getUpvoteCount() + ")");
    }

    private void handleCampusUpvote() {
        Complaint selected = campusTableModel.getComplaintAt(campusTable.getSelectedRow());
        if (selected == null) {
            return;
        }
        try {
            int newCount = complaintService.upvoteComplaint(selected, student);
            JOptionPane.showMessageDialog(this,
                    "Upvoted complaint #" + selected.getDisplayId() + " (Total: " + newCount + ").",
                    "Upvote Recorded", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Upvote Notice", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void updateSelectedComplaintDetails() {
        Complaint selected = myTableModel.getComplaintAt(myComplaintsTable.getSelectedRow());
        if (selected == null) {
            detailTextArea.setText("Select a complaint above to view details, timeline history, and before/after photos.");
            timelinePanel.setStatus(null);
            viewTimelineBtn.setEnabled(false);
            viewPhotosBtn.setEnabled(false);
            feedbackButton.setEnabled(false);
            return;
        }
        timelinePanel.setStatus(selected.getStatus());
        viewTimelineBtn.setEnabled(true);
        viewPhotosBtn.setEnabled(true);

        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(selected.getTitle())
          .append(selected.isEscalated() ? "   [ESCALATED >48h]" : "").append("\n");
        sb.append("Department: ").append(selected.getDepartment().getDisplayName())
          .append("  |  Location: ").append(selected.getLocation())
          .append("  |  Upvotes: ").append(selected.getUpvoteCount()).append("\n");
        sb.append("Description: ").append(selected.getDescription()).append("\n");
        sb.append("Admin Remarks: ")
          .append(selected.getAdminRemarks() == null || selected.getAdminRemarks().isBlank()
                  ? "No remarks yet." : selected.getAdminRemarks());

        if (selected.hasFeedback()) {
            sb.append("\nYour Feedback: ").append(selected.getFeedbackRating()).append("/5");
            if (selected.getFeedbackComment() != null && !selected.getFeedbackComment().isBlank()) {
                sb.append(" — \"").append(selected.getFeedbackComment()).append("\"");
            }
        }

        detailTextArea.setText(sb.toString());
        feedbackButton.setEnabled(selected.getStatus() == ComplaintStatus.RESOLVED);
        feedbackButton.setText(selected.hasFeedback() ? "Update Feedback" : "Rate Resolution");
    }

    private void openFeedbackDialog() {
        Complaint selected = myTableModel.getComplaintAt(myComplaintsTable.getSelectedRow());
        if (selected == null) {
            return;
        }

        JDialog dialog = new JDialog(this, "Rate Complaint #" + selected.getDisplayId(), true);
        dialog.setSize(420, 290);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout(10, 12));
        panel.setBackground(Theme.BG_CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        StarRatingPanel starPanel = new StarRatingPanel(
                selected.getFeedbackRating() != null ? selected.getFeedbackRating() : 5
        );

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        JLabel prompt = new JLabel("How satisfied are you with the resolution?", SwingConstants.LEFT);
        prompt.setFont(Theme.FONT_BODY_BOLD);
        top.add(prompt, BorderLayout.NORTH);
        top.add(starPanel, BorderLayout.CENTER);

        JTextArea commentArea = new JTextArea(4, 25);
        commentArea.setFont(Theme.FONT_BODY);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        commentArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        if (selected.getFeedbackComment() != null) {
            commentArea.setText(selected.getFeedbackComment());
        }

        JButton saveBtn = Theme.createPrimaryButton("Submit Rating");
        saveBtn.addActionListener(e -> {
            try {
                complaintService.submitFeedback(
                        selected,
                        student,
                        starPanel.getSelectedRating(),
                        commentArea.getText()
                );
                JOptionPane.showMessageDialog(dialog, "Thank you for your feedback!",
                        "Feedback Saved", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                refreshData();
            } catch (ValidationException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(commentArea), BorderLayout.CENTER);
        panel.add(saveBtn, BorderLayout.SOUTH);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }
}
