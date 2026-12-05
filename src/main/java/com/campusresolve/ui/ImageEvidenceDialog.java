package com.campusresolve.ui;

import com.campusresolve.model.Complaint;
import com.campusresolve.model.ComplaintImage;
import com.campusresolve.model.EvidenceType;
import com.campusresolve.model.Role;
import com.campusresolve.model.User;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.ImageStorageService;
import com.campusresolve.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Image;
import java.nio.file.Path;
import java.util.List;

/**
 * Side-by-side Before-and-After Photo Evidence Viewer and Manager.
 * Allows students to manage Before photos (own complaints) and admins to manage After photos.
 */
public class ImageEvidenceDialog extends JDialog {
    private final Complaint complaint;
    private final User currentUser;
    private final ComplaintService complaintService;

    private final JPanel beforeGrid = new JPanel(new GridLayout(0, 1, 0, 10));
    private final JPanel afterGrid = new JPanel(new GridLayout(0, 1, 0, 10));

    public ImageEvidenceDialog(Frame owner, Complaint complaint, User currentUser, ComplaintService complaintService) {
        super(owner, "Photo Evidence - Complaint #" + complaint.getDisplayId(), true);
        this.complaint = complaint;
        this.currentUser = currentUser;
        this.complaintService = complaintService;

        setSize(860, 560);
        setLocationRelativeTo(owner);

        initUi();
        reloadImages();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG_APP);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Before & After Evidence — #" + complaint.getDisplayId() + " " + complaint.getTitle());
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        root.add(title, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);

        boolean canEditBefore = isBeforeOwner();
        boolean canEditAfter = currentUser != null && currentUser.getRole() == Role.ADMIN;

        columns.add(buildEvidenceColumn("Before (Student Issue Photos)", EvidenceType.BEFORE, beforeGrid, canEditBefore));
        columns.add(buildEvidenceColumn("After (Admin Resolution Photos)", EvidenceType.AFTER, afterGrid, canEditAfter));

        root.add(columns, BorderLayout.CENTER);

        JButton closeBtn = Theme.createSecondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildEvidenceColumn(String heading, EvidenceType type, JPanel grid, boolean canEdit) {
        Theme.RoundedPanel card = Theme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel lbl = new JLabel(heading);
        lbl.setFont(Theme.FONT_SECTION);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        top.add(lbl, BorderLayout.WEST);

        if (canEdit) {
            JButton addBtn = Theme.createPrimaryButton("+ Upload");
            addBtn.addActionListener(e -> handleUpload(type));
            top.add(addBtn, BorderLayout.EAST);
        }

        grid.setBackground(Color.WHITE);
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private boolean isBeforeOwner() {
        if (currentUser == null || currentUser.getRole() != Role.STUDENT) {
            return false;
        }
        if (currentUser.getFirebaseUid() != null && complaint.getStudentUid() != null) {
            return currentUser.getFirebaseUid().equals(complaint.getStudentUid());
        }
        return complaint.getStudentId() == currentUser.getId();
    }

    private void reloadImages() {
        boolean canEditBefore = isBeforeOwner();
        boolean canEditAfter = currentUser != null && currentUser.getRole() == Role.ADMIN;

        populateGrid(beforeGrid, complaintService.getImages(complaint, EvidenceType.BEFORE), canEditBefore);
        populateGrid(afterGrid, complaintService.getImages(complaint, EvidenceType.AFTER), canEditAfter);
    }

    private void populateGrid(JPanel grid, List<ComplaintImage> images, boolean canEdit) {
        grid.removeAll();
        if (images.isEmpty()) {
            JLabel empty = new JLabel("No photos uploaded yet.", SwingConstants.CENTER);
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(Theme.TEXT_MUTED);
            grid.add(empty);
        } else {
            for (ComplaintImage img : images) {
                grid.add(buildImageTile(img, canEdit));
            }
        }
        grid.revalidate();
        grid.repaint();
    }

    private JPanel buildImageTile(ComplaintImage img, boolean canEdit) {
        Theme.RoundedPanel tile = new Theme.RoundedPanel(10, Theme.BG_SUBTLE, Theme.BORDER_LIGHT);
        tile.setLayout(new BorderLayout(8, 6));
        tile.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JLabel preview = new JLabel("", SwingConstants.CENTER);
        preview.setPreferredSize(new Dimension(320, 140));
        if (img.getBase64Data() != null && !img.getBase64Data().isBlank()) {
            byte[] bytes = java.util.Base64.getDecoder().decode(img.getBase64Data());
            ImageIcon raw = new ImageIcon(bytes);
            Image scaled = raw.getImage().getScaledInstance(300, 135, Image.SCALE_SMOOTH);
            preview.setIcon(new ImageIcon(scaled));
        } else {
            Path resolved = complaintService.resolveImagePath(img);
            if (resolved != null && resolved.toFile().exists()) {
                ImageIcon raw = new ImageIcon(resolved.toAbsolutePath().toString());
                Image scaled = raw.getImage().getScaledInstance(300, 135, Image.SCALE_SMOOTH);
                preview.setIcon(new ImageIcon(scaled));
            } else {
                preview.setText("Image file missing: " + img.getRelativePath());
            }
        }

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel nameLbl = new JLabel(img.getOriginalFileName());
        nameLbl.setFont(Theme.FONT_SMALL_BOLD);
        nameLbl.setForeground(Theme.TEXT_SECONDARY);
        footer.add(nameLbl, BorderLayout.WEST);

        if (canEdit) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            btns.setOpaque(false);
            JButton replaceBtn = Theme.createSecondaryButton("Replace");
            replaceBtn.setFont(Theme.FONT_SMALL_BOLD);
            replaceBtn.addActionListener(e -> handleReplace(img));

            JButton removeBtn = Theme.createSecondaryButton("Remove");
            removeBtn.setFont(Theme.FONT_SMALL_BOLD);
            removeBtn.addActionListener(e -> handleRemove(img));

            btns.add(replaceBtn);
            btns.add(removeBtn);
            footer.add(btns, BorderLayout.EAST);
        }

        tile.add(preview, BorderLayout.CENTER);
        tile.add(footer, BorderLayout.SOUTH);
        return tile;
    }

    private void handleUpload(EvidenceType type) {
        Path chosen = chooseImageFile();
        if (chosen == null) {
            return;
        }
        try {
            complaintService.attachEvidenceImage(complaint, currentUser, type, chosen);
            reloadImages();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Upload Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleReplace(ComplaintImage img) {
        Path chosen = chooseImageFile();
        if (chosen == null) {
            return;
        }
        try {
            complaintService.replaceEvidenceImage(complaint, img, currentUser, chosen);
            reloadImages();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Replace Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleRemove(ComplaintImage img) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove image '" + img.getOriginalFileName() + "'?",
                "Confirm Removal", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            complaintService.removeEvidenceImage(complaint, img, currentUser);
            reloadImages();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Remove Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Path chooseImageFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Evidence Image (JPG, JPEG, PNG - Max 5 MB)");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Images (JPG, JPEG, PNG - max " + (ImageStorageService.MAX_FILE_SIZE_BYTES / (1024 * 1024)) + " MB)",
                "jpg", "jpeg", "png"));
        int result = chooser.showOpenDialog(this);
        return result == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }
}
