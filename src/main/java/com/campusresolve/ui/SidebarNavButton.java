package com.campusresolve.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Interactive sidebar navigation button with active indicator pill and hover state.
 */
public class SidebarNavButton extends JButton {
    private boolean active = false;
    private boolean hovered = false;

    public SidebarNavButton(String text) {
        super(text);
        setFont(Theme.FONT_BODY_BOLD);
        setHorizontalAlignment(SwingConstants.LEFT);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 14));
        setMaximumSize(new Dimension(210, 42));
        setPreferredSize(new Dimension(210, 42));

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

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Theme.PRIMARY : Theme.TEXT_SECONDARY);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (active) {
            g2.setColor(Theme.PRIMARY_LIGHT);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.setColor(Theme.PRIMARY);
            g2.fillRoundRect(0, 6, 4, getHeight() - 12, 4, 4);
        } else if (hovered) {
            g2.setColor(Theme.BG_HOVER);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
