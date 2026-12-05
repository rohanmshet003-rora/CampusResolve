package com.campusresolve.ui;

import com.campusresolve.model.ComplaintStatus;
import com.campusresolve.model.Priority;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;

/**
 * Renders Priority and Status values as true rounded pill badges inside JTable cells.
 */
public class BadgeCellRenderer extends JPanel implements TableCellRenderer {
    private final JLabel badgeLabel = new JLabel();
    private Color pillBg = Theme.BG_SUBTLE;
    private Color pillFg = Theme.TEXT_PRIMARY;

    public BadgeCellRenderer() {
        setLayout(new GridBagLayout());
        setOpaque(true);
        badgeLabel.setFont(Theme.FONT_SMALL_BOLD);
        badgeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        badgeLabel.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        add(badgeLabel);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        setBackground(isSelected ? Theme.PRIMARY_LIGHT : (row % 2 == 0 ? Color.WHITE : Theme.BG_SUBTLE));

        if (value instanceof Priority priority) {
            badgeLabel.setText(priority.getDisplayName());
            pillBg = Theme.priorityBg(priority);
            pillFg = Theme.priorityFg(priority);
        } else if (value instanceof ComplaintStatus status) {
            badgeLabel.setText(status.getDisplayName());
            pillBg = Theme.statusBg(status);
            pillFg = Theme.statusFg(status);
        } else if ("ESCALATED".equals(value)) {
            badgeLabel.setText("ESCALATED (>48h)");
            pillBg = Theme.HIGH_BG;
            pillFg = Theme.HIGH_FG;
        } else {
            badgeLabel.setText(value == null ? "" : value.toString());
            pillBg = Theme.BG_SUBTLE;
            pillFg = Theme.TEXT_MUTED;
        }
        badgeLabel.setForeground(pillFg);
        return this;
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = badgeLabel.getWidth();
        int h = badgeLabel.getHeight();
        int x = badgeLabel.getX();
        int y = badgeLabel.getY();
        g2.setColor(pillBg);
        g2.fillRoundRect(x, y, w, h, h, h);
        g2.dispose();
        super.paintChildren(g);
    }
}
