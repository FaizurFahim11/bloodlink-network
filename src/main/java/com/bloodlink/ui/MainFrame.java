package com.bloodlink.ui;

import com.bloodlink.db.Database;
import com.bloodlink.role.NavItem;
import com.bloodlink.role.Role;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.ui.components.WorkAreaPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

/** Application shell: header, role-specific sidebar and a card area for the work areas. */
public class MainFrame extends JFrame {

    private final Session session;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, WorkAreaPanel> created = new HashMap<>();
    private final List<JLabel> navLabels = new ArrayList<>();
    private final List<NavItem> menu;

    public MainFrame(Session session) {
        super("BloodLink Network — " + session.getRole());
        this.session = session;
        this.menu = Role.forType(session.getRole()).createMenu(session);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setSize(1320, 820);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(header(), BorderLayout.NORTH);
        root.add(sidebar(), BorderLayout.WEST);
        content.setBackground(UiTheme.BACKGROUND);
        root.add(content, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        setContentPane(root);
        if (!menu.isEmpty()) {
            open(0);
        }
    }

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(UiTheme.PRIMARY);
        h.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 16));
        JLabel logo = new JLabel("❤  BloodLink Network");
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 19));
        JLabel where = new JLabel("   " + session.getEnterpriseName()
                + (session.getUser().getNetworkName() == null ? "" : "  ·  " + session.getUser().getNetworkName()));
        where.setForeground(new Color(0xFF, 0xDA, 0xDA));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        left.add(logo);
        left.add(where);

        JLabel who = new JLabel("<html><div style='text-align:right'><b>" + session.getUser().getDisplayName()
                + "</b><br>" + session.getRole() + "</div></html>");
        who.setForeground(Color.WHITE);
        JButton logout = UiTheme.button("Log out", UiTheme.PRIMARY_DARK);
        logout.addActionListener(e -> logout());
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.add(who);
        right.add(Box.createHorizontalStrut(14));
        right.add(logout);
        h.add(left, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JPanel sidebar() {
        JPanel side = new JPanel();
        side.setBackground(UiTheme.SIDEBAR);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(232, 0));
        side.setBorder(BorderFactory.createEmptyBorder(18, 0, 18, 0));
        JLabel caption = new JLabel("  " + (session.getRole().isAdmin() ? "ADMINISTRATION" : "WORKSPACE"));
        caption.setForeground(new Color(0x8A, 0x93, 0xA6));
        caption.setFont(UiTheme.SMALL.deriveFont(Font.BOLD));
        caption.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 0));
        caption.setAlignmentX(LEFT_ALIGNMENT);
        side.add(caption);
        for (int i = 0; i < menu.size(); i++) {
            final int index = i;
            JLabel item = new JLabel(menu.get(i).label());
            item.setOpaque(true);
            item.setBackground(UiTheme.SIDEBAR);
            item.setForeground(new Color(0xD6, 0xDB, 0xE4));
            item.setFont(UiTheme.BODY);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.setBorder(BorderFactory.createEmptyBorder(11, 24, 11, 10));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            item.setAlignmentX(LEFT_ALIGNMENT);
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            item.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    open(index);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    if (item.getClientProperty("active") == null) {
                        item.setBackground(UiTheme.SIDEBAR_HOVER);
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (item.getClientProperty("active") == null) {
                        item.setBackground(UiTheme.SIDEBAR);
                    }
                }
            });
            navLabels.add(item);
            side.add(item);
        }
        side.add(Box.createVerticalGlue());
        return side;
    }

    private JPanel footer() {
        JPanel f = new JPanel(new BorderLayout());
        f.setBackground(new Color(0xE9, 0xEC, 0xF1));
        f.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14));
        JLabel db = new JLabel("Connected to MySQL: " + Database.describeTarget());
        db.setFont(UiTheme.SMALL);
        db.setForeground(UiTheme.MUTED);
        f.add(db, BorderLayout.WEST);
        return f;
    }

    /** Shows a work area (created on first use) and refreshes it from the database. */
    public void open(int index) {
        NavItem item = menu.get(index);
        WorkAreaPanel panel = created.get(item.label());
        if (panel == null) {
            WorkAreaPanel[] holder = new WorkAreaPanel[1];
            boolean ok = Ui.run(this, () -> holder[0] = item.factory().get());
            if (!ok || holder[0] == null) {
                return;
            }
            panel = holder[0];
            created.put(item.label(), panel);
            content.add(panel, item.label());
        }
        for (int i = 0; i < navLabels.size(); i++) {
            JLabel l = navLabels.get(i);
            boolean active = i == index;
            l.putClientProperty("active", active ? Boolean.TRUE : null);
            l.setBackground(active ? UiTheme.PRIMARY : UiTheme.SIDEBAR);
            l.setForeground(active ? Color.WHITE : new Color(0xD6, 0xDB, 0xE4));
            l.setFont(active ? UiTheme.BODY_BOLD : UiTheme.BODY);
        }
        cards.show(content, item.label());
        panel.refresh();
    }

    public List<NavItem> getMenu() {
        return menu;
    }

    private void logout() {
        if (Ui.confirm(this, "Log out of BloodLink?")) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
