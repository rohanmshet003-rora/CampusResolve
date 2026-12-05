package com.campusresolve.ui;

import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.Priority;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Senior-grade light-theme design tokens, soft-shadow cards, gradient panels,
 * circular avatars, and interactive hover buttons.
 */
public final class Theme {
    public static final Color BG_APP = new Color(0xF6, 0xF8, 0xFC);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SIDEBAR = Color.WHITE;
    public static final Color BG_SUBTLE = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_HOVER = new Color(0xE2, 0xE8, 0xF0);

    public static final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BORDER_FOCUS = new Color(0x4F, 0x46, 0xE5);

    // Indigo-Violet signature palette
    public static final Color PRIMARY = new Color(0x4F, 0x46, 0xE5);
    public static final Color PRIMARY_HOVER = new Color(0x43, 0x38, 0xCA);
    public static final Color ACCENT_VIOLET = new Color(0x7C, 0x3A, 0xED);
    public static final Color PRIMARY_LIGHT = new Color(0xEE, 0xF2, 0xFF);

    public static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_SECONDARY = new Color(0x47, 0x55, 0x69);
    public static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);

    public static final Color HIGH_BG = new Color(0xFE, 0xE2, 0xE2);
    public static final Color HIGH_FG = new Color(0xDC, 0x26, 0x26);

    public static final Color MEDIUM_BG = new Color(0xFE, 0xF3, 0xC7);
    public static final Color MEDIUM_FG = new Color(0xD9, 0x77, 0x06);

    public static final Color LOW_BG = new Color(0xD1, 0xFA, 0xE5);
    public static final Color LOW_FG = new Color(0x05, 0x96, 0x69);

    public static final Color INFO_BG = new Color(0xE0, 0xE7, 0xFF);
    public static final Color INFO_FG = new Color(0x4F, 0x46, 0xE5);

    public static final Font FONT_BRAND = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    public static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 23);
    public static final Font FONT_SUBTITLE = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    public static final Font FONT_SECTION = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    public static final Font FONT_STAT_VALUE = new Font(Font.SANS_SERIF, Font.BOLD, 28);

    private Theme() {
    }

    public static Border cardBorder() {
        return BorderFactory.createEmptyBorder(16, 18, 16, 18);
    }

    public static Border inputBorder(boolean focused) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(focused ? BORDER_FOCUS : BORDER_LIGHT, focused ? 2 : 1),
                BorderFactory.createEmptyBorder(focused ? 6 : 7, focused ? 9 : 10, focused ? 6 : 7, focused ? 9 : 10)
        );
    }

    public static RoundedPanel createCardPanel() {
        RoundedPanel panel = new RoundedPanel(16, BG_CARD, BORDER_LIGHT, true);
        panel.setBorder(cardBorder());
        return panel;
    }

    public static JButton createPrimaryButton(String text) {
        return new ModernButton(text, PRIMARY, PRIMARY_HOVER, Color.WHITE, null);
    }

    public static JButton createSecondaryButton(String text) {
        return new ModernButton(text, BG_SUBTLE, BG_HOVER, TEXT_PRIMARY, BORDER_LIGHT);
    }

    public static void styleField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setBackground(Color.WHITE);
        field.setForeground(TEXT_PRIMARY);
        field.setBorder(inputBorder(false));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(inputBorder(true));
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(inputBorder(false));
            }
        });
    }

    public static void styleComponent(JComponent component) {
        component.setFont(FONT_BODY);
        component.setBackground(Color.WHITE);
        component.setForeground(TEXT_PRIMARY);
    }

    public static Color priorityBg(Priority priority) {
        return switch (priority) {
            case HIGH -> HIGH_BG;
            case MEDIUM -> MEDIUM_BG;
            case LOW -> LOW_BG;
        };
    }

    public static Color priorityFg(Priority priority) {
        return switch (priority) {
            case HIGH -> HIGH_FG;
            case MEDIUM -> MEDIUM_FG;
            case LOW -> LOW_FG;
        };
    }

    public static Color statusBg(ComplaintStatus status) {
        return switch (status) {
            case PENDING -> MEDIUM_BG;
            case IN_PROGRESS -> INFO_BG;
            case RESOLVED -> LOW_BG;
        };
    }

    public static Color statusFg(ComplaintStatus status) {
        return switch (status) {
            case PENDING -> MEDIUM_FG;
            case IN_PROGRESS -> INFO_FG;
            case RESOLVED -> LOW_FG;
        };
    }

    /**
     * Rounded card panel with optional soft drop-shadow.
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final boolean shadow;
        private Color fillColor;
        private Color strokeColor;

        public RoundedPanel(int radius, Color fillColor, Color strokeColor) {
            this(radius, fillColor, strokeColor, false);
        }

        public RoundedPanel(int radius, Color fillColor, Color strokeColor, boolean shadow) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.strokeColor = strokeColor;
            this.shadow = shadow;
            setOpaque(false);
        }

        public void setFillColor(Color fillColor) {
            this.fillColor = fillColor;
            repaint();
        }

        public void setStrokeColor(Color strokeColor) {
            this.strokeColor = strokeColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int pad = shadow ? 3 : 0;

            if (shadow) {
                g2.setColor(new Color(15, 23, 42, 12));
                g2.fillRoundRect(2, 3, w - 4, h - 4, radius, radius);
                g2.setColor(new Color(15, 23, 42, 8));
                g2.fillRoundRect(1, 2, w - 2, h - 2, radius, radius);
            }

            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, w - 1 - pad, h - 1 - pad, radius, radius);
            if (strokeColor != null) {
                g2.setColor(strokeColor);
                g2.drawRoundRect(0, 0, w - 1 - pad, h - 1 - pad, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Gradient hero banner panel (Indigo -> Violet) for dashboard headers.
     */
    public static class GradientBannerPanel extends JPanel {
        private final int radius;

        public GradientBannerPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(0, 0, PRIMARY, getWidth(), getHeight(), ACCENT_VIOLET);
            g2.setPaint(gp);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Circular initials avatar badge for sidebar user profile.
     */
    public static class AvatarBadge extends JLabel {
        public AvatarBadge(String fullName) {
            super(extractInitials(fullName), SwingConstants.CENTER);
            setFont(FONT_BODY_BOLD);
            setForeground(Color.WHITE);
            setPreferredSize(new Dimension(38, 38));
            setMinimumSize(new Dimension(38, 38));
            setMaximumSize(new Dimension(38, 38));
        }

        private static String extractInitials(String name) {
            if (name == null || name.isBlank()) {
                return "U";
            }
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, 1).toUpperCase();
            }
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(0, 0, PRIMARY, getWidth(), getHeight(), ACCENT_VIOLET);
            g2.setPaint(gp);
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Rounded button with hover state.
     */
    public static class ModernButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private final Color borderColor;
        private boolean hovered = false;

        public ModernButton(String text, Color normalBg, Color hoverBg, Color fg, Color borderColor) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;

            setFont(FONT_BODY_BOLD);
            setForeground(fg);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg = !isEnabled() ? BG_SUBTLE : (hovered ? hoverBg : normalBg);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
