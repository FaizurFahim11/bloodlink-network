package com.bloodlink.ui.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** KPI tile: a big number with a caption and a coloured accent bar. */
public class StatCard extends JPanel {

    private final JLabel value = new JLabel("0");
    private final Color accent;

    public StatCard(String caption, Color accent) {
        super(new BorderLayout(0, 4));
        this.accent = accent;
        setBackground(UiTheme.CARD);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 20, 14, 16)));
        JLabel cap = new JLabel(caption);
        cap.setForeground(UiTheme.MUTED);
        cap.setFont(UiTheme.BODY);
        value.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 28));
        value.setForeground(UiTheme.TEXT);
        add(cap, BorderLayout.NORTH);
        add(value, BorderLayout.CENTER);
    }

    public void setValue(Object v) {
        value.setText(String.valueOf(v));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(accent);
        g.fillRect(0, 0, 5, getHeight());
    }
}
