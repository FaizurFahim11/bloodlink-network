package com.bloodlink.ui.components;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** White panel with a border and optional heading, used to group content. */
public class Card extends JPanel {

    public Card(String heading, JComponent content) {
        super(new BorderLayout(0, 10));
        setBackground(UiTheme.CARD);
        setBorder(UiTheme.cardBorder());
        if (heading != null) {
            add(UiTheme.section(heading), BorderLayout.NORTH);
        }
        if (content != null) {
            add(content, BorderLayout.CENTER);
        }
    }

    public static JPanel padded(JComponent c, int pad) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));
        p.add(c);
        return p;
    }
}
