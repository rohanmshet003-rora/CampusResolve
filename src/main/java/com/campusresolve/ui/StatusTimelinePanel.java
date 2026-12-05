package com.campusresolve.ui;

import com.campusresolve.model.ComplaintStatus;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Visual 3-step horizontal progress stepper showing complaint lifecycle status.
 */
public class StatusTimelinePanel extends JPanel {
    private ComplaintStatus currentStatus;

    public StatusTimelinePanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(280, 56));
    }

    public void setStatus(ComplaintStatus status) {
        this.currentStatus = status;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (currentStatus == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int stepIndex = switch (currentStatus) {
            case PENDING -> 0;
            case IN_PROGRESS -> 1;
            case RESOLVED -> 2;
        };

        int margin = 36;
        int w = Math.max(180, getWidth());
        int y = 18;
        int[] xs = {margin, w / 2, w - margin};
        String[] labels = {"Pending", "In Progress", "Resolved"};

        // Connecting track lines
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(stepIndex >= 1 ? Theme.PRIMARY : Theme.BORDER_LIGHT);
        g2.drawLine(xs[0], y, xs[1], y);
        g2.setColor(stepIndex >= 2 ? Theme.LOW_FG : Theme.BORDER_LIGHT);
        g2.drawLine(xs[1], y, xs[2], y);

        g2.setFont(Theme.FONT_SMALL_BOLD);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < 3; i++) {
            boolean completed = i <= stepIndex;
            Color nodeColor = i == 2 && stepIndex == 2
                    ? Theme.LOW_FG
                    : (completed ? Theme.PRIMARY : Theme.BORDER_LIGHT);

            g2.setColor(nodeColor);
            g2.fillOval(xs[i] - 9, y - 9, 18, 18);

            g2.setColor(Color.WHITE);
            if (completed) {
                g2.drawString("\u2713", xs[i] - 4, y + 4);
            }

            g2.setColor(completed ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
            int lw = fm.stringWidth(labels[i]);
            g2.drawString(labels[i], xs[i] - lw / 2, y + 26);
        }

        g2.dispose();
    }
}
