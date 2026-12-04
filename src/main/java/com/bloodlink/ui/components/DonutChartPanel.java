package com.bloodlink.ui.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Donut chart with legend, painted with Java2D. */
public class DonutChartPanel extends JPanel {

    private Map<String, Integer> data = new LinkedHashMap<>();
    private Map<String, Color> colors = new LinkedHashMap<>();

    public DonutChartPanel() {
        setBackground(UiTheme.CARD);
        setPreferredSize(new Dimension(420, 240));
    }

    public void setData(Map<String, Integer> data, Map<String, Color> colorOverrides) {
        this.data = new LinkedHashMap<>(data);
        this.colors = colorOverrides == null ? new LinkedHashMap<>() : new LinkedHashMap<>(colorOverrides);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(UiTheme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int total = data.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            g2.setColor(UiTheme.MUTED);
            String s = "No data yet";
            g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, getHeight() / 2);
            g2.dispose();
            return;
        }
        int size = Math.min(getHeight() - 20, getWidth() / 2 - 20);
        int cx = 14;
        int cy = (getHeight() - size) / 2;
        double start = 90;
        int i = 0;
        int legendX = cx + size + 24;
        int legendY = Math.max(14, (getHeight() - data.size() * 20) / 2 + 10);
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            Color c = colors.getOrDefault(e.getKey(), UiTheme.CHART[i % UiTheme.CHART.length]);
            double extent = 360.0 * e.getValue() / total;
            g2.setColor(c);
            g2.fill(new Arc2D.Double(cx, cy, size, size, start, -extent, Arc2D.PIE));
            start -= extent;
            g2.fillRoundRect(legendX, legendY + i * 20 - 9, 10, 10, 3, 3);
            g2.setColor(UiTheme.TEXT);
            String label = BarChartPanel.fit(e.getKey() + "  " + e.getValue(), fm, getWidth() - legendX - 22);
            g2.drawString(label, legendX + 16, legendY + i * 20);
            i++;
        }
        int hole = (int) (size * 0.58);
        g2.setColor(getBackground());
        g2.fillOval(cx + (size - hole) / 2, cy + (size - hole) / 2, hole, hole);
        g2.setColor(UiTheme.TEXT);
        g2.setFont(UiTheme.SECTION);
        fm = g2.getFontMetrics();
        String t = String.valueOf(total);
        g2.drawString(t, cx + (size - fm.stringWidth(t)) / 2, cy + size / 2 + 6);
        g2.setStroke(new BasicStroke(1));
        g2.dispose();
    }
}
