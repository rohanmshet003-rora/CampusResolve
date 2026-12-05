package com.campusresolve.ui;

import javax.swing.BorderFactory;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Colour-coded campus location heatmap visualizing complaint density across buildings/areas.
 */
public class LocationHeatmapPanel extends Theme.RoundedPanel {
    private Map<String, Long> locationCounts = new LinkedHashMap<>();

    public LocationHeatmapPanel() {
        super(16, Theme.BG_CARD, Theme.BORDER_LIGHT, true);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(new Dimension(420, 220));
    }

    public void setLocationCounts(Map<String, Long> counts) {
        this.locationCounts = counts != null ? new LinkedHashMap<>(counts) : new LinkedHashMap<>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(Theme.FONT_SECTION);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString("Campus Location Heatmap", 18, 28);

        if (locationCounts.isEmpty()) {
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString("No location data available yet.", 18, 60);
            g2.dispose();
            return;
        }

        long max = locationCounts.values().stream().mapToLong(Long::longValue).max().orElse(1);
        int cols = 3;
        int gap = 10;
        int startX = 18;
        int startY = 44;
        int tileW = Math.max(100, (getWidth() - startX * 2 - gap * (cols - 1)) / cols);
        int tileH = 54;

        int index = 0;
        for (Map.Entry<String, Long> entry : locationCounts.entrySet()) {
            if (index >= 6) {
                break;
            }
            int row = index / cols;
            int col = index % cols;
            int x = startX + col * (tileW + gap);
            int y = startY + row * (tileH + gap);

            long count = entry.getValue();
            Color[] palette = heatColors(count, max);

            g2.setColor(palette[0]);
            g2.fillRoundRect(x, y, tileW, tileH, 10, 10);
            g2.setColor(palette[1]);
            g2.drawRoundRect(x, y, tileW, tileH, 10, 10);

            g2.setFont(Theme.FONT_SMALL_BOLD);
            g2.setColor(palette[2]);
            String loc = truncate(entry.getKey(), g2.getFontMetrics(), tileW - 16);
            g2.drawString(loc, x + 10, y + 22);

            g2.setFont(Theme.FONT_SMALL);
            g2.drawString(count + (count == 1 ? " complaint" : " complaints"), x + 10, y + 40);

            index++;
        }

        // Legend at bottom
        int ly = getHeight() - 16;
        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString("Intensity:  Low (Green)  \u2192  Moderate (Amber)  \u2192  Hotspot (Red)", 18, ly);

        g2.dispose();
    }

    private Color[] heatColors(long count, long max) {
        double ratio = max <= 1 ? 0.5 : (double) count / max;
        if (count >= 3 || ratio >= 0.75) {
            return new Color[]{Theme.HIGH_BG, Theme.HIGH_FG, Theme.HIGH_FG};
        }
        if (count == 2 || ratio >= 0.45) {
            return new Color[]{Theme.MEDIUM_BG, Theme.MEDIUM_FG, Theme.MEDIUM_FG};
        }
        return new Color[]{Theme.LOW_BG, Theme.LOW_FG, Theme.LOW_FG};
    }

    private String truncate(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String t = text;
        while (t.length() > 3 && fm.stringWidth(t + "...") > maxWidth) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }
}
