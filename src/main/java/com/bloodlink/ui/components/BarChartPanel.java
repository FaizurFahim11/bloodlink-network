package com.bloodlink.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Minimal vertical bar chart painted with Java2D (no external chart library needed). */
public class BarChartPanel extends JPanel {

    private Map<String, Integer> data = new LinkedHashMap<>();
    private final Color color;
    private String emptyText = "No data yet";

    public BarChartPanel(Color color) {
        this.color = color;
        setBackground(UiTheme.CARD);
        setPreferredSize(new Dimension(420, 240));
    }

    public void setData(Map<String, Integer> data) {
        this.data = new LinkedHashMap<>(data);
        repaint();
    }

    public void setEmptyText(String text) {
        this.emptyText = text;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(UiTheme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int w = getWidth();
        int h = getHeight();
        int left = 34;
        int bottom = 30;
        int top = 16;
        int plotH = h - top - bottom;
        int max = data.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        if (data.isEmpty() || max == 0) {
            g2.setColor(UiTheme.MUTED);
            g2.drawString(emptyText, (w - fm.stringWidth(emptyText)) / 2, h / 2);
            g2.dispose();
            return;
        }
        int step = niceStep(max);
        int axisMax = ((max + step - 1) / step) * step;
        // grid
        for (int v = 0; v <= axisMax; v += step) {
            int y = top + plotH - (int) ((double) v / axisMax * plotH);
            g2.setColor(UiTheme.BORDER);
            g2.drawLine(left, y, w - 8, y);
            g2.setColor(UiTheme.MUTED);
            String s = String.valueOf(v);
            g2.drawString(s, left - 6 - fm.stringWidth(s), y + 4);
        }
        int n = data.size();
        double slot = (double) (w - left - 12) / n;
        int barW = (int) Math.max(8, Math.min(48, slot * 0.6));
        int i = 0;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            int x = left + 4 + (int) (i * slot + (slot - barW) / 2);
            int bh = (int) ((double) e.getValue() / axisMax * plotH);
            int y = top + plotH - bh;
            g2.setColor(color);
            g2.fillRoundRect(x, y, barW, bh, 6, 6);
            g2.fillRect(x, y + Math.min(3, bh), barW, Math.max(0, bh - 3));
            g2.setColor(UiTheme.TEXT);
            String val = String.valueOf(e.getValue());
            g2.drawString(val, x + (barW - fm.stringWidth(val)) / 2, y - 4);
            String label = fit(e.getKey(), fm, (int) slot - 2);
            g2.setColor(UiTheme.MUTED);
            g2.drawString(label, x + (barW - fm.stringWidth(label)) / 2, h - bottom + 16);
            i++;
        }
        g2.dispose();
    }

    private static int niceStep(int max) {
        if (max <= 5) {
            return 1;
        }
        if (max <= 10) {
            return 2;
        }
        if (max <= 25) {
            return 5;
        }
        return (int) Math.ceil(max / 5.0 / 10) * 10;
    }

    static String fit(String s, FontMetrics fm, int width) {
        if (fm.stringWidth(s) <= width) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && fm.stringWidth(t + "…") > width) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }
}
