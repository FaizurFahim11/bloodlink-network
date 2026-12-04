package com.bloodlink.ui.components;

import com.bloodlink.service.Session;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Base class of every role work area: shows a title/subtitle header above the content and
 * reloads its data each time it becomes visible.
 */
public abstract class WorkAreaPanel extends JPanel implements Refreshable {

    protected final Session session;
    private final JPanel body = new JPanel(new BorderLayout(14, 14));

    protected WorkAreaPanel(Session session, String title, String subtitle) {
        super(new BorderLayout(0, 16));
        this.session = session;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(UiTheme.title(title));
        header.add(javax.swing.Box.createVerticalStrut(4));
        header.add(UiTheme.subtitle(subtitle));
        add(header, BorderLayout.NORTH);
        body.setOpaque(false);
        add(body, BorderLayout.CENTER);
    }

    protected JPanel body() {
        return body;
    }

    protected void setBody(JComponent content) {
        body.removeAll();
        body.add(content, BorderLayout.CENTER);
        body.revalidate();
    }

    /** Safely reloads data; errors are shown in a dialog instead of breaking the screen. */
    @Override
    public final void refresh() {
        Ui.run(this, this::reload);
    }

    protected abstract void reload();
}
