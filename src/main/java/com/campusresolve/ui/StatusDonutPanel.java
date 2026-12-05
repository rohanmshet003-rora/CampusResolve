package com.campusresolve.ui;

import com.campusresolve.model.DashboardStats;

import javax.swing.BorderFactory;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Custom Graphics2D Donut Chart visualizing resolution rate and status distribution.
 */
public class StatusDonutPanel extends Theme.RoundedPanel {
    private long pending;
    private long inProgress;
    private long resolved;

    public StatusDonutPanel() {
        super(16, Theme.BG_CARD, Theme.BORDER_LIGHT, true);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(new Dimension(320, 220));
    }

    public void setStats(DashboardStats stats) {
        if (stats != null) {
            this.pending = stats.getPendingCount();
            this.inProgress = stats.getInProgressCount();
            this.resolved = stats.getResolvedCount();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(Theme.FONT_SECTION);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString("Resolution Breakdown", 18, 28);

        long total = pending + inProgress + resolved;
        int size = 128;
        int cx = 32;
        int cy = 54;

        if (total == 0) {
            g2.setColor(Theme.BG_SUBTLE);
            g2.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(cx, cy, size, size);
        } else {
            g2.setStroke(new BasicStroke(16f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            int startAngle = 90;

            int resolvedAngle = (int) Math.round(360.0 * resolved / total);
            int inProgressAngle = (int) Math.round(360.0 * inProgress / total);
            int pendingAngle = 360 - resolvedAngle - inProgressAngle;

            if (resolvedAngle > 0) {
                g2.setColor(Theme.LOW_FG);
                g2.drawArc(cx, cy, size, size, startAngle, -resolvedAngle);
                startAngle -= resolvedAngle;
            }
            if (inProgressAngle > 0) {
                g2.setColor(Theme.PRIMARY);
                g2.drawArc(cx, cy, size, size, startAngle, -inProgressAngle);
                startAngle -= inProgressAngle;
            }
            if (pendingAngle > 0) {
                g2.setColor(Theme.MEDIUM_FG);
                g2.drawArc(cx, cy, size, size, startAngle, -pendingAngle);
            }
        }

        // Center percentage text
        int pct = total == 0 ? 0 : (int) Math.round(100.0 * resolved / total);
        String pctText = pct + "%";
        g2.setFont(Theme.FONT_TITLE);
        FontMetrics fm = g2.getFontMetrics();
        int textX = cx + (size - fm.stringWidth(pctText)) / 2;
        int textY = cy + size / 2 + 4;
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString(pctText, textX, textY);

        g2.setFont(Theme.FONT_SMALL);
        FontMetrics fmSmall = g2.getFontMetrics();
        String subText = "Resolved";
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(subText, cx + (size - fmSmall.stringWidth(subText)) / 2, textY + 16);

        // Legend on the right
        int lx = cx + size + 30;
        drawLegendItem(g2, lx, 78, Theme.LOW_FG, "Resolved", resolved);
        drawLegendItem(g2, lx, 112, Theme.PRIMARY, "In Progress", inProgress);
        drawLegendItem(g2, lx, 146, Theme.MEDIUM_FG, "Pending", pending);

        g2.dispose();
    }

    private void drawLegendItem(Graphics2D g2, int x, int y, Color color, String label, long count) {
        g2.setColor(color);
        g2.fillOval(x, y - 9, 10, 10);
        g2.setFont(Theme.FONT_BODY);
        g2.setColor(Theme.TEXT_SECONDARY);
        g2.drawString(label + " (" + count + ")", x + 18, y);
    }
}
