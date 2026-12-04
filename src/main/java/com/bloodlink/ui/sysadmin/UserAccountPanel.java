package com.bloodlink.ui.sysadmin;

import com.bloodlink.model.Employee;
import com.bloodlink.model.Enterprise;
import com.bloodlink.model.Organization;
import com.bloodlink.model.UserAccount;
import com.bloodlink.role.RoleType;
import com.bloodlink.service.AdminService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.UiTheme;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * User account management. The system admin sees every account; an enterprise admin sees and
 * manages only the staff of their own enterprise (scoped mode).
 */
public class UserAccountPanel extends CrudPanel<UserAccount> {

    private final AdminService admin = new AdminService();
    private final Integer scopeEnterpriseId;
    private final JTextField first = new JTextField();
    private final JTextField last = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JComboBox<RoleType> role = new JComboBox<>();
    private final JComboBox<Enterprise> enterprise = new JComboBox<>();
    private final JComboBox<Organization> organization = new JComboBox<>();
    private final JCheckBox active = new JCheckBox("Account active", true);
    private final JLabel passwordHint = new JLabel();
    private List<Enterprise> enterprises = List.of();
    private boolean updatingCombos;

    public UserAccountPanel(Session session, Integer scopeEnterpriseId) {
        super(session, scopeEnterpriseId == null ? "User Accounts" : "Staff Accounts",
                scopeEnterpriseId == null ? "Every employee account across the ecosystem"
                        : "Accounts for the staff of " + session.getEnterpriseName(), "User");
        this.scopeEnterpriseId = scopeEnterpriseId;
        List<RoleType> roles = Arrays.stream(RoleType.values())
                .filter(r -> scopeEnterpriseId == null || (r != RoleType.SYSTEM_ADMIN
                        && r.getEnterpriseType() == session.getUser().getRole().getEnterpriseType()))
                .toList();
        role.setModel(new DefaultComboBoxModel<>(roles.toArray(new RoleType[0])));
        role.addActionListener(e -> {
            if (!updatingCombos) {
                refreshEnterpriseChoices(null);
            }
        });
        enterprise.addActionListener(e -> {
            if (!updatingCombos) {
                refreshOrganizationChoices(null);
            }
        });
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<UserAccount> m) {
        m.column("ID", UserAccount::getId).column("Username", UserAccount::getUsername)
                .column("Name", UserAccount::getDisplayName).column("Role", UserAccount::getRole)
                .column("Enterprise", u -> Fmt.text(u.getEnterpriseName()))
                .column("Organization", u -> Fmt.text(u.getOrganizationName()))
                .column("Active", u -> u.isActive() ? "Yes" : "No")
                .column("Last login", u -> Fmt.dateTime(u.getLastLogin()));
    }

    @Override
    protected void buildForm(FormPanel f) {
        passwordHint.setForeground(UiTheme.MUTED);
        passwordHint.setFont(UiTheme.SMALL);
        active.setOpaque(false);
        f.add("First name", first).add("Last name", last).add("Email", email).add("Phone", phone)
                .add("Username", username).add("Password", password).addFull(passwordHint)
                .add("Role", role).add("Enterprise", enterprise).add("Organization", organization).addFull(active);
    }

    @Override
    protected List<UserAccount> loadRows() {
        return admin.listUsers(scopeEnterpriseId);
    }

    @Override
    protected void afterReload() {
        enterprises = admin.listEnterprises().stream()
                .filter(e -> scopeEnterpriseId == null || e.getId() == scopeEnterpriseId).toList();
    }

    @Override
    protected void fillForm(UserAccount u) {
        first.setText(u.getEmployee().getFirstName());
        last.setText(u.getEmployee().getLastName());
        email.setText(Fmt.text(u.getEmployee().getEmail()));
        phone.setText(Fmt.text(u.getEmployee().getPhone()));
        username.setText(u.getUsername());
        password.setText("");
        passwordHint.setText("Leave blank to keep the current password.");
        active.setSelected(u.isActive());
        updatingCombos = true;
        role.setSelectedItem(u.getRole());
        updatingCombos = false;
        refreshEnterpriseChoices(u.getEnterpriseId());
        refreshOrganizationChoices(u.getOrganizationId());
    }

    @Override
    protected void clearForm() {
        first.setText("");
        last.setText("");
        email.setText("");
        phone.setText("");
        username.setText("");
        password.setText("");
        passwordHint.setText("Minimum 6 characters.");
        active.setSelected(true);
        updatingCombos = true;
        if (role.getItemCount() > 0) {
            role.setSelectedIndex(0);
        }
        updatingCombos = false;
        refreshEnterpriseChoices(null);
    }

    private void refreshEnterpriseChoices(Integer selectId) {
        RoleType r = (RoleType) role.getSelectedItem();
        updatingCombos = true;
        try {
            if (r == null || r.getEnterpriseType() == null) {
                enterprise.setModel(new DefaultComboBoxModel<>());
                enterprise.setEnabled(false);
            } else {
                Enterprise[] options = enterprises.stream().filter(e -> e.getType() == r.getEnterpriseType())
                        .toArray(Enterprise[]::new);
                enterprise.setModel(new DefaultComboBoxModel<>(options));
                enterprise.setEnabled(options.length > 1);
                for (Enterprise e : options) {
                    if (selectId != null && e.getId() == selectId) {
                        enterprise.setSelectedItem(e);
                    }
                }
            }
        } finally {
            updatingCombos = false;
        }
        refreshOrganizationChoices(null);
    }

    private void refreshOrganizationChoices(Integer selectId) {
        RoleType r = (RoleType) role.getSelectedItem();
        Enterprise e = (Enterprise) enterprise.getSelectedItem();
        if (r == null || e == null) {
            organization.setModel(new DefaultComboBoxModel<>());
            organization.setEnabled(false);
            return;
        }
        Organization[] options = admin.listOrganizations(e.getId()).stream()
                .filter(o -> o.getType().getMemberRole() == r).toArray(Organization[]::new);
        organization.setModel(new DefaultComboBoxModel<>(options));
        organization.setEnabled(options.length > 1);
        for (Organization o : options) {
            if (selectId != null && o.getId() == selectId) {
                organization.setSelectedItem(o);
            }
        }
    }

    @Override
    protected UserAccount readForm(UserAccount existing) {
        UserAccount u = new UserAccount();
        Employee emp = new Employee();
        if (existing != null) {
            u.setId(existing.getId());
            emp.setId(existing.getEmployee().getId());
        }
        emp.setFirstName(first.getText());
        emp.setLastName(last.getText());
        emp.setEmail(email.getText());
        emp.setPhone(phone.getText());
        u.setEmployee(emp);
        u.setUsername(username.getText());
        u.setRole((RoleType) role.getSelectedItem());
        Organization o = (Organization) organization.getSelectedItem();
        u.setOrganizationId(o == null ? null : o.getId());
        u.setActive(active.isSelected());
        return u;
    }

    @Override
    protected UserAccount persist(UserAccount u) {
        UserAccount saved = admin.saveUser(u, new String(password.getPassword()), session);
        password.setText("");
        if (Objects.equals(saved.getId(), session.getUserId())) {
            session.getUser().getEmployee().setFirstName(saved.getEmployee().getFirstName());
            session.getUser().getEmployee().setLastName(saved.getEmployee().getLastName());
        }
        return saved;
    }

    @Override
    protected void remove(UserAccount u) {
        admin.deleteUser(u, session);
    }

    @Override
    protected String describe(UserAccount u) {
        return u.getUsername();
    }
}
