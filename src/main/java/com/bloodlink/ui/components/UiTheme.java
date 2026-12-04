package com.bloodlink.ui.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;

/** Colours, fonts and factory methods that give the application a consistent look. */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0xC6, 0x28, 0x28);
    public static final Color PRIMARY_DARK = new Color(0x8E, 0x0F, 0x14);
    public static final Color SIDEBAR = new Color(0x1E, 0x23, 0x2E);
    public static final Color SIDEBAR_HOVER = new Color(0x2C, 0x33, 0x42);
    public static final Color BACKGROUND = new Color(0xF4, 0xF5, 0xF8);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE2, 0xE5, 0xEB);
    public static final Color TEXT = new Color(0x1F, 0x29, 0x37);
    public static final Color MUTED = new Color(0x6B, 0x72, 0x80);
    public static final Color SUCCESS = new Color(0x2E, 0x7D, 0x32);
    public static final Color WARNING = new Color(0xE6, 0x7E, 0x00);
    public static final Color INFO = new Color(0x15, 0x65, 0xC0);
    public static final Color DANGER = new Color(0xB0, 0x1E, 0x1E);
    public static final Color NEUTRAL = new Color(0x55, 0x60, 0x70);

    public static final Color[] CHART = {
        new Color(0xC6, 0x28, 0x28), new Color(0x15, 0x65, 0xC0), new Color(0x2E, 0x7D, 0x32),
        new Color(0xE6, 0x7E, 0x00), new Color(0x6A, 0x1B, 0x9A), new Color(0x00, 0x83, 0x8F),
        new Color(0x8D, 0x6E, 0x63), new Color(0x54, 0x6E, 0x7A), new Color(0xAD, 0x14, 0x57),
        new Color(0x9E, 0x9D, 0x24), new Color(0x45, 0x5A, 0x64), new Color(0xF0, 0x62, 0x92), new Color(0x7C, 0xB3, 0x42)
    };

    public static final String FONT_FAMILY = "SansSerif";
    public static final Font BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font SMALL = new Font(FONT_FAMILY, Font.PLAIN, 11);
    public static final Font TITLE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font SECTION = new Font(FONT_FAMILY, Font.BOLD, 15);

    private UiTheme() {
    }

    /** Installs the Nimbus look and feel with BloodLink colours. */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // fall back to the default look and feel
        }
        UIManager.put("nimbusBase", new Color(0x3A, 0x41, 0x4F));
        UIManager.put("nimbusBlueGrey", new Color(0xCF, 0xD4, 0xDC));
        UIManager.put("control", BACKGROUND);
        UIManager.put("nimbusSelectionBackground", PRIMARY);
        UIManager.put("nimbusFocus", new Color(0xE5, 0x73, 0x73));
        UIManager.put("Table.alternateRowColor", new Color(0xFA, 0xFB, 0xFC));
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("ToolTip.background", Color.WHITE);
        FontUIResource f = new FontUIResource(BODY);
        for (String key : new String[] {"Label.font", "Button.font", "TextField.font", "PasswordField.font",
            "ComboBox.font", "Table.font", "TableHeader.font", "TextArea.font", "CheckBox.font", "Spinner.font",
            "List.font", "OptionPane.messageFont", "OptionPane.buttonFont", "TabbedPane.font", "FormattedTextField.font",
            "RadioButton.font", "ToolTip.font"}) {
            UIManager.put(key, f);
        }
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SUBTITLE);
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SECTION);
        l.setForeground(TEXT);
        return l;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static JButton primaryButton(String text) {
        return new FlatButton(text, PRIMARY);
    }

    public static JButton button(String text, Color color) {
        return new FlatButton(text, color);
    }

    public static JButton secondaryButton(String text) {
        return new FlatButton(text, NEUTRAL);
    }

    /** Flat, rounded, coloured button that renders identically on every platform. */
    public static class FlatButton extends JButton {

        private final Color base;

        public FlatButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(BODY_BOLD);
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 90), Math.max(d.height, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = !isEnabled() ? new Color(0xC4, 0xC9, 0xD1)
                    : getModel().isPressed() ? base.darker()
                    : getModel().isRollover() ? brighter(base) : base;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }

        private static Color brighter(Color c) {
            return new Color(Math.min(255, c.getRed() + 22), Math.min(255, c.getGreen() + 22),
                    Math.min(255, c.getBlue() + 22));
        }
    }
}
