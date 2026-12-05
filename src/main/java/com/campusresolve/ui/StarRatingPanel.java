package com.campusresolve.ui;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Interactive 1-to-5 star rating selector with hover preview.
 */
public class StarRatingPanel extends JPanel {
    private static final Color STAR_ACTIVE = new Color(0xF5, 0x9E, 0x0B);
    private static final Color STAR_INACTIVE = new Color(0xCB, 0xD5, 0xE1);

    private final JButton[] stars = new JButton[5];
    private int selectedRating = 5;
    private int hoverRating = 0;

    public StarRatingPanel(int initialRating) {
        this.selectedRating = Math.max(1, Math.min(5, initialRating));
        setLayout(new FlowLayout(FlowLayout.LEFT, 4, 0));
        setOpaque(false);

        for (int i = 0; i < 5; i++) {
            final int starValue = i + 1;
            JButton starBtn = new JButton("\u2605");
            starBtn.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
            starBtn.setBorderPainted(false);
            starBtn.setContentAreaFilled(false);
            starBtn.setFocusPainted(false);
            starBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            starBtn.addActionListener(e -> {
                selectedRating = starValue;
                refreshStars();
            });
            starBtn.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hoverRating = starValue;
                    refreshStars();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoverRating = 0;
                    refreshStars();
                }
            });

            stars[i] = starBtn;
            add(starBtn);
        }
        refreshStars();
    }

    public int getSelectedRating() {
        return selectedRating;
    }

    private void refreshStars() {
        int activeLimit = hoverRating > 0 ? hoverRating : selectedRating;
        for (int i = 0; i < 5; i++) {
            stars[i].setForeground((i + 1) <= activeLimit ? STAR_ACTIVE : STAR_INACTIVE);
        }
    }
}
