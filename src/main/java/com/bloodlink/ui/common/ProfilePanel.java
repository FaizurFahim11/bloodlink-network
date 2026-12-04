package com.bloodlink.ui.common;

import com.bloodlink.service.AuthService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.Card;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.ui.components.WorkAreaPanel;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Every user can update their own contact details and password. */
public class ProfilePanel extends WorkAreaPanel {

    private final AuthService auth = new AuthService();
    private final JTextField first = new JTextField(18);
    private final JTextField last = new JTextField(18);
    private final JTextField email = new JTextField(18);
    private final JTextField phone = new JTextField(18);
    private final JLabel info = new JLabel();
    private final JPasswordField current = new JPasswordField(18);
    private final JPasswordField next = new JPasswordField(18);
    private final JPasswordField confirm = new JPasswordField(18);

    public ProfilePanel(Session session) {
        super(session, "My Profile", "Your account in the BloodLink network");
        JButton save = UiTheme.primaryButton("Save Profile");
        save.addActionListener(e -> Ui.run(this, () -> {
            auth.updateProfile(session, first.getText(), last.getText(), email.getText(), phone.getText());
            Ui.info(this, "Profile updated.");
        }));
        JButton change = UiTheme.primaryButton("Change Password");
        change.addActionListener(e -> {
            boolean ok = Ui.run(this, () -> auth.changePassword(session, current.getPassword(), next.getPassword(),
                    confirm.getPassword()));
            if (ok) {
                current.setText("");
                next.setText("");
                confirm.setText("");
                Ui.info(this, "Password changed.");
            }
        });
        FormPanel profile = new FormPanel().add("First name", first).add("Last name", last).add("Email", email)
                .add("Phone", phone).addFull(info).addFull(buttons(save)).fill();
        FormPanel password = new FormPanel().add("Current password", current).add("New password", next)
                .add("Confirm new password", confirm).addFull(buttons(change)).fill();
        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);
        grid.add(new Card("Contact details", profile));
        grid.add(new Card("Password", password));
        JPanel wrapper = new JPanel(new java.awt.BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(grid, java.awt.BorderLayout.NORTH);
        setBody(wrapper);
    }

    private static JPanel buttons(JButton b) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(b);
        return p;
    }

    @Override
    protected void reload() {
        var u = session.getUser();
        first.setText(u.getEmployee().getFirstName());
        last.setText(u.getEmployee().getLastName());
        email.setText(Fmt.text(u.getEmployee().getEmail()));
        phone.setText(Fmt.text(u.getEmployee().getPhone()));
        info.setText("<html>Username: <b>" + u.getUsername() + "</b> &nbsp;·&nbsp; Role: <b>" + u.getRole()
                + "</b><br>Enterprise: " + session.getEnterpriseName()
                + (u.getOrganizationName() == null ? "" : " &nbsp;·&nbsp; Organization: " + u.getOrganizationName())
                + "</html>");
        info.setForeground(UiTheme.MUTED);
    }
}
