package com.bloodlink.ui;

import com.bloodlink.service.AuthService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.Ui;
import com.bloodlink.ui.components.UiTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** Sign-in window. */
public class LoginFrame extends JFrame {

    private final AuthService auth = new AuthService();
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);

    public LoginFrame() {
        super("BloodLink Network — Sign in");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 560);
        setResizable(false);
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        setContentPane(root);
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, UiTheme.PRIMARY, getWidth(), getHeight(), UiTheme.PRIMARY_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(90, 44, 40, 40));
        JLabel logo = new JLabel("❤ BloodLink");
        logo.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 38));
        logo.setForeground(Color.WHITE);
        JLabel tag = new JLabel("<html>Connecting hospitals and blood banks so the right unit reaches the right "
                + "patient — on time.</html>");
        tag.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 16));
        tag.setForeground(new Color(0xFF, 0xE3, 0xE3));
        tag.setMaximumSize(new Dimension(360, 80));
        JLabel bullets = new JLabel("<html>• Doctors request blood for patients<br>• Hospital admins approve & order"
                + "<br>• Blood bank labs crossmatch units<br>• Deliveries tracked end-to-end</html>");
        bullets.setForeground(Color.WHITE);
        bullets.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 14));
        p.add(logo);
        p.add(Box.createVerticalStrut(18));
        p.add(tag);
        p.add(Box.createVerticalStrut(30));
        p.add(bullets);
        return p;
    }

    private JPanel formPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.title("Welcome back");
        JLabel sub = UiTheme.subtitle("Sign in to your BloodLink account");
        JLabel ul = new JLabel("Username");
        JLabel pl = new JLabel("Password");
        ul.setForeground(UiTheme.MUTED);
        pl.setForeground(UiTheme.MUTED);
        username.setMaximumSize(new Dimension(320, 34));
        password.setMaximumSize(new Dimension(320, 34));
        username.setName("username");
        password.setName("password");
        JButton signIn = UiTheme.primaryButton("Sign in");
        signIn.setMaximumSize(new Dimension(320, 40));
        signIn.addActionListener(e -> attemptLogin());
        password.addActionListener(e -> attemptLogin());
        username.addActionListener(e -> password.requestFocusInWindow());
        JLabel demo = new JLabel("<html><span style='color:#6B7280'>Demo accounts: sysadmin / admin123 · "
                + "hadmin / hadmin123 · drsmith / doctor123 · bbadmin / bbadmin123 · labtech / lab123</span></html>");
        demo.setFont(UiTheme.SMALL);
        demo.setMaximumSize(new Dimension(320, 60));
        for (javax.swing.JComponent c : new javax.swing.JComponent[] {title, sub, ul, username, pl, password, signIn, demo}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        form.add(title);
        form.add(Box.createVerticalStrut(4));
        form.add(sub);
        form.add(Box.createVerticalStrut(26));
        form.add(ul);
        form.add(Box.createVerticalStrut(4));
        form.add(username);
        form.add(Box.createVerticalStrut(14));
        form.add(pl);
        form.add(Box.createVerticalStrut(4));
        form.add(password);
        form.add(Box.createVerticalStrut(22));
        form.add(signIn);
        form.add(Box.createVerticalStrut(22));
        form.add(demo);
        form.setPreferredSize(new Dimension(320, 380));
        outer.add(form);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(outer);
        return wrap;
    }

    private void attemptLogin() {
        Session[] holder = new Session[1];
        if (Ui.run(this, () -> holder[0] = auth.login(username.getText(), password.getPassword()))) {
            dispose();
            new MainFrame(holder[0]).setVisible(true);
        } else {
            password.setText("");
            password.requestFocusInWindow();
        }
    }
}
