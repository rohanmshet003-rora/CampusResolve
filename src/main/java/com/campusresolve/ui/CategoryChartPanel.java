package com.campusresolve.ui;

import com.campusresolve.model.ComplaintCategory;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.EnumMap;
import java.util.Map;

/**
 * Custom Graphics2D horizontal bar chart visualizing complaint volume by category.
 */
public class CategoryChartPanel extends Theme.RoundedPanel {
    private Map<ComplaintCategory, Long> data = new EnumMap<>(ComplaintCategory.class);

    public CategoryChartPanel() {
        super(14, Theme.BG_CARD, Theme.BORDER_LIGHT);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(new Dimension(420, 220));
    }

    public void setData(Map<ComplaintCategory, Long> counts) {
        this.data = new EnumMap<>(ComplaintCategory.class);
        if (counts != null) {
            this.data.putAll(counts);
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
        g2.drawString("Complaints by Category", 18, 28);

        ComplaintCategory[] categories = ComplaintCategory.values();
        long maxCount = 1;
        for (ComplaintCategory cat : categories) {
            maxCount = Math.max(maxCount, data.getOrDefault(cat, 0L));
        }

        Color[] barColors = {
                Theme.PRIMARY,
                new Color(0xF5, 0x9E, 0x0B),
                new Color(0x10, 0xB9, 0x81),
                new Color(0x8B, 0x5C, 0xF6),
                new Color(0xEC, 0x48, 0x99)
        };

        int startY = 48;
        int rowHeight = 32;
        int labelWidth = 115;
        int rightPad = 48;
        int trackWidth = Math.max(80, getWidth() - labelWidth - rightPad - 24);

        g2.setFont(Theme.FONT_BODY);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < categories.length; i++) {
            ComplaintCategory cat = categories[i];
            long count = data.getOrDefault(cat, 0L);
            int y = startY + i * rowHeight;

            g2.setColor(Theme.TEXT_SECONDARY);
            g2.drawString(cat.getDisplayName(), 18, y + 16);

            // Background track
            g2.setColor(Theme.BG_SUBTLE);
            g2.fillRoundRect(labelWidth, y + 4, trackWidth, 16, 8, 8);

            // Filled bar
            int fillW = count == 0 ? 0 : Math.max(12, (int) ((count * 1.0 / maxCount) * trackWidth));
            g2.setColor(barColors[i % barColors.length]);
            g2.fillRoundRect(labelWidth, y + 4, fillW, 16, 8, 8);

            // Count label
            String countStr = String.valueOf(count);
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.drawString(countStr, labelWidth + trackWidth + 10, y + 16 + (fm.getAscent() - fm.getHeight()) / 2);
        }

        g2.dispose();
    }
}
