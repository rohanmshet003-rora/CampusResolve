package com.campusresolve.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Interactive rounded statistics card with hover highlight and optional click action.
 */
public class StatCard extends Theme.RoundedPanel {
    private final JLabel valueLabel;
    private final JLabel subtitleLabel;
    private final Color accentColor;
    private Runnable onClick;

    public StatCard(String title, String initialValue, String subtitle, Color accentColor) {
        super(14, Theme.BG_CARD, Theme.BORDER_LIGHT);
        this.accentColor = accentColor;

        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_SMALL_BOLD);
        titleLabel.setForeground(Theme.TEXT_SECONDARY);

        valueLabel = new JLabel(initialValue);
        valueLabel.setFont(Theme.FONT_STAT_VALUE);
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(Theme.FONT_SMALL);
        subtitleLabel.setForeground(Theme.TEXT_MUTED);

        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        centerPanel.setOpaque(false);
        centerPanel.add(valueLabel);
        centerPanel.add(subtitleLabel);

        add(titleLabel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                setFillColor(Theme.BG_SUBTLE);
                setStrokeColor(accentColor);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setFillColor(Theme.BG_CARD);
                setStrokeColor(Theme.BORDER_LIGHT);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
            }
        });
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
        setCursor(onClick != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setSubtitle(String subtitle) {
        subtitleLabel.setText(subtitle);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(accentColor);
        g2.fillRoundRect(12, 0, getWidth() - 24, 4, 4, 4);
        g2.dispose();
    }
}
