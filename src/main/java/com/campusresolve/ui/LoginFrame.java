package com.campusresolve.ui;

import com.campusresolve.model.Administrator;
import com.campusresolve.model.Role;
import com.campusresolve.model.Student;
import com.campusresolve.model.User;
import com.campusresolve.service.AuthService;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Modern split-panel Login window with interactive role pills, show/hide password,
 * 1-click demo login, and student registration.
 */
public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final ComplaintService complaintService;

    private Role selectedRole = Role.STUDENT;
    private final JButton studentTabBtn = new JButton("Student");
    private final JButton adminTabBtn = new JButton("Administrator");

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton togglePassBtn = Theme.createSecondaryButton("Show");
    private final JLabel statusLabel = new JLabel(" ");
    private boolean passwordVisible = false;

    public LoginFrame(AuthService authService, ComplaintService complaintService) {
        this.authService = authService;
        this.complaintService = complaintService;

        setTitle("CampusResolve - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(840, 560));
        setLocationRelativeTo(null);

        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(buildBrandPanel());
        root.add(buildFormPanel());
        setContentPane(root);
    }

    private JPanel buildBrandPanel() {
        JPanel left = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.PRIMARY, getWidth(), getHeight(), Theme.ACCENT_VIOLET));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillOval(-60, -60, 220, 220);
                g2.fillOval(getWidth() - 140, getHeight() - 140, 240, 240);
                g2.dispose();
            }
        };
        left.setBorder(BorderFactory.createEmptyBorder(40, 36, 40, 36));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel badge = new JLabel("  SMART CAMPUS PORTAL  ");
        badge.setFont(Theme.FONT_SMALL_BOLD);
        badge.setForeground(Theme.PRIMARY);
        badge.setOpaque(true);
        badge.setBackground(Color.WHITE);
        badge.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("CampusResolve");
        title.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 30));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel("<html>Report campus issues in seconds, get automatic priority triage, and track resolution in real time.</html>");
        tagline.setFont(Theme.FONT_BODY);
        tagline.setForeground(new Color(0xDB, 0xEA, 0xFE));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(badge);
        content.add(Box.createVerticalStrut(18));
        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(tagline);
        content.add(Box.createVerticalStrut(28));

        String[] highlights = {
                "\u2713  Instant keyword-based priority detection",
                "\u2713  Real-time status tracking & admin remarks",
                "\u2713  Live analytics & student satisfaction ratings",
                "\u2713  Persistent SQLite storage with salted hashes"
        };
        for (String h : highlights) {
            JLabel lbl = new JLabel(h);
            lbl.setFont(Theme.FONT_BODY_BOLD);
            lbl.setForeground(Color.WHITE);
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(lbl);
            content.add(Box.createVerticalStrut(10));
        }

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        left.add(content, gbc);
        return left;
    }

    private JPanel buildFormPanel() {
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Theme.BG_APP);
        right.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        Theme.RoundedPanel card = Theme.createCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        card.setPreferredSize(new Dimension(370, 470));

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.TEXT_PRIMARY);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Choose your role and sign in to continue");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(heading);
        card.add(Box.createVerticalStrut(4));
        card.add(sub);
        card.add(Box.createVerticalStrut(18));

        // Interactive segmented role selector
        Theme.RoundedPanel roleTabs = new Theme.RoundedPanel(10, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
        roleTabs.setLayout(new GridLayout(1, 2, 4, 0));
        roleTabs.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        roleTabs.setMaximumSize(new Dimension(340, 42));
        roleTabs.setAlignmentX(Component.LEFT_ALIGNMENT);

        configureRoleTab(studentTabBtn, Role.STUDENT);
        configureRoleTab(adminTabBtn, Role.ADMIN);
        roleTabs.add(studentTabBtn);
        roleTabs.add(adminTabBtn);
        updateRoleTabStyles();

        card.add(roleTabs);
        card.add(Box.createVerticalStrut(16));

        Theme.styleField(usernameField);
        Theme.styleField(passwordField);

        card.add(createLabeledRow("Email", usernameField));
        card.add(Box.createVerticalStrut(12));

        // Password field with show/hide button
        JPanel passWrapper = new JPanel(new BorderLayout(6, 0));
        passWrapper.setOpaque(false);
        passWrapper.add(passwordField, BorderLayout.CENTER);
        togglePassBtn.setFont(Theme.FONT_SMALL_BOLD);
        togglePassBtn.setPreferredSize(new Dimension(64, 34));
        togglePassBtn.addActionListener(e -> togglePasswordVisibility());
        passWrapper.add(togglePassBtn, BorderLayout.EAST);

        card.add(createLabeledRow("Password", passWrapper));
        card.add(Box.createVerticalStrut(8));

        statusLabel.setFont(Theme.FONT_SMALL_BOLD);
        statusLabel.setForeground(Theme.HIGH_FG);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(10));

        JButton loginBtn = Theme.createPrimaryButton("Sign In");
        loginBtn.setMaximumSize(new Dimension(340, 40));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.addActionListener(e -> handleLogin());
        getRootPane().setDefaultButton(loginBtn);
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(10));

        JButton registerBtn = Theme.createSecondaryButton("Create New Student Account");
        registerBtn.setMaximumSize(new Dimension(340, 36));
        registerBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerBtn.addActionListener(e -> openRegistrationDialog());
        card.add(registerBtn);
        card.add(Box.createVerticalStrut(16));

        // Quick demo fill bar
        Theme.RoundedPanel demoBox = new Theme.RoundedPanel(10, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
        demoBox.setLayout(new BorderLayout(0, 6));
        demoBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        demoBox.setMaximumSize(new Dimension(340, 74));
        demoBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel demoLbl = new JLabel("Quick Demo Access:");
        demoLbl.setFont(Theme.FONT_SMALL_BOLD);
        demoLbl.setForeground(Theme.TEXT_SECONDARY);

        JPanel demoBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        demoBtns.setOpaque(false);

        JButton demoStudentBtn = Theme.createSecondaryButton("Demo Student");
        demoStudentBtn.setFont(Theme.FONT_SMALL_BOLD);
        demoStudentBtn.addActionListener(e -> {
            selectedRole = Role.STUDENT;
            updateRoleTabStyles();
            usernameField.setText("student1@campus.edu");
            passwordField.setText("student123");
            statusLabel.setText(" ");
        });

        JButton demoAdminBtn = Theme.createSecondaryButton("Demo Admin");
        demoAdminBtn.setFont(Theme.FONT_SMALL_BOLD);
        demoAdminBtn.addActionListener(e -> {
            selectedRole = Role.ADMIN;
            updateRoleTabStyles();
            usernameField.setText("admin@campusresolve.com");
            passwordField.setText("Admin@123");
            statusLabel.setText(" ");
        });

        demoBtns.add(demoStudentBtn);
        demoBtns.add(demoAdminBtn);
        demoBox.add(demoLbl, BorderLayout.NORTH);
        demoBox.add(demoBtns, BorderLayout.CENTER);
        card.add(demoBox);

        right.add(card, new GridBagConstraints());
        return right;
    }

    private void configureRoleTab(JButton btn, Role role) {
        btn.setFont(Theme.FONT_BODY_BOLD);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            selectedRole = role;
            updateRoleTabStyles();
            statusLabel.setText(" ");
        });
    }

    private void updateRoleTabStyles() {
        boolean isStudent = selectedRole == Role.STUDENT;
        studentTabBtn.setBackground(isStudent ? Color.WHITE : Theme.BG_SUBTLE);
        studentTabBtn.setForeground(isStudent ? Theme.PRIMARY : Theme.TEXT_SECONDARY);
        adminTabBtn.setBackground(!isStudent ? Color.WHITE : Theme.BG_SUBTLE);
        adminTabBtn.setForeground(!isStudent ? Theme.PRIMARY : Theme.TEXT_SECONDARY);
    }

    private JPanel createLabeledRow(String labelText, Component comp) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(340, 62));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(Theme.FONT_SMALL_BOLD);
        label.setForeground(Theme.TEXT_PRIMARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(comp, BorderLayout.CENTER);
        return panel;
    }

    private void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        passwordField.setEchoChar(passwordVisible ? (char) 0 : '\u2022');
        togglePassBtn.setText(passwordVisible ? "Hide" : "Show");
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        try {
            User user;
            try {
                user = authService.login(username, password, selectedRole);
            } catch (ValidationException ex) {
                if (authService.isFirebaseEnabled()
                        && selectedRole == Role.STUDENT
                        && "student1@campus.edu".equalsIgnoreCase(username.trim())
                        && "Invalid email or password.".equals(ex.getMessage())) {
                    authService.registerStudent(
                            "student1", "Demo Student", "student1@campus.edu",
                            password, "CS2024001", "Computer Science");
                    user = authService.login(username, password, selectedRole);
                } else {
                    throw ex;
                }
            }
            dispose();
            if (user instanceof Administrator admin) {
                new AdminDashboardFrame(admin, authService, complaintService).setVisible(true);
            } else if (user instanceof Student student) {
                new StudentDashboardFrame(student, authService, complaintService).setVisible(true);
            }
        } catch (ValidationException ex) {
            statusLabel.setText(ex.getMessage());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Unexpected error: " + ex.getMessage(),
                    "Login Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegistrationDialog() {
        JDialog dialog = new JDialog(this, "Register Student Account", true);
        dialog.setSize(440, 440);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.BG_CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JTextField regUsername = new JTextField(18);
        JTextField regName = new JTextField(18);
        JTextField regEmail = new JTextField(18);
        JTextField regRoll = new JTextField(18);
        JTextField regDept = new JTextField(18);
        JPasswordField regPassword = new JPasswordField(18);

        JTextField[] fields = {regUsername, regName, regEmail, regRoll, regDept, regPassword};
        for (JTextField f : fields) {
            Theme.styleField(f);
        }

        String[] labels = {"Username *", "Full Name *", "Email *", "Roll Number *", "Department *", "Password *"};
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.32;
            JLabel lbl = new JLabel(labels[i], SwingConstants.LEFT);
            lbl.setFont(Theme.FONT_SMALL_BOLD);
            lbl.setForeground(Theme.TEXT_PRIMARY);
            panel.add(lbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.68;
            panel.add(fields[i], gbc);
        }

        JButton submitBtn = Theme.createPrimaryButton("Create Student Account");
        submitBtn.addActionListener(e -> {
            try {
                Student created = authService.registerStudent(
                        regUsername.getText(),
                        regName.getText(),
                        regEmail.getText(),
                        new String(regPassword.getPassword()),
                        regRoll.getText(),
                        regDept.getText()
                );
                JOptionPane.showMessageDialog(dialog,
                        "Welcome, " + created.getFullName() + "! Your account is ready.",
                        "Registration Complete", JOptionPane.INFORMATION_MESSAGE);
                usernameField.setText(authService.isFirebaseEnabled()
                        ? created.getEmail() : created.getUsername());
                passwordField.setText("");
                selectedRole = Role.STUDENT;
                updateRoleTabStyles();
                dialog.dispose();
            } catch (ValidationException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        gbc.gridx = 0;
        gbc.gridy = labels.length;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(16, 6, 4, 6);
        panel.add(submitBtn, gbc);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }
}
