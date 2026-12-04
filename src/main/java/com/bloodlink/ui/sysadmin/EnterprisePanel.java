package com.bloodlink.ui.sysadmin;

import com.bloodlink.model.Enterprise;
import com.bloodlink.model.EnterpriseType;
import com.bloodlink.model.Network;
import com.bloodlink.model.Organization;
import com.bloodlink.service.AdminService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.util.Validation;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/** System admin: manage enterprises; their organizations are created automatically. */
public class EnterprisePanel extends CrudPanel<Enterprise> {

    private final AdminService admin = new AdminService();
    private final JTextField name = new JTextField();
    private final JComboBox<EnterpriseType> type = new JComboBox<>(EnterpriseType.values());
    private final JComboBox<Network> network = new JComboBox<>();
    private final JTextField address = new JTextField();
    private final JTextField phone = new JTextField();
    private final JLabel orgs = new JLabel();
    private final JLabel mission = new JLabel();

    public EnterprisePanel(Session session) {
        super(session, "Enterprises", "Hospitals and blood banks participating in each network", "Enterprise");
        type.addActionListener(e -> showMission());
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<Enterprise> m) {
        m.column("ID", Enterprise::getId).column("Enterprise", Enterprise::getName).column("Type", Enterprise::getType)
                .column("Network", Enterprise::getNetworkName).column("Phone", e -> Fmt.text(e.getPhone()));
    }

    @Override
    protected void buildForm(FormPanel f) {
        orgs.setForeground(UiTheme.MUTED);
        mission.setForeground(UiTheme.MUTED);
        f.add("Name", name).add("Type", type).add("Network", network).add("Address", address).add("Phone", phone)
                .addFull(mission).addFull(orgs);
    }

    @Override
    protected List<Enterprise> loadRows() {
        return admin.listEnterprises();
    }

    @Override
    protected void afterReload() {
        Object current = network.getSelectedItem();
        network.setModel(new DefaultComboBoxModel<>(admin.listNetworks().toArray(new Network[0])));
        if (current instanceof Network n) {
            selectNetwork(n.getId());
        }
    }

    @Override
    protected void fillForm(Enterprise e) {
        name.setText(e.getName());
        type.setSelectedItem(e.getType());
        type.setEnabled(false);
        selectNetwork(e.getNetworkId());
        address.setText(Fmt.text(e.getAddress()));
        phone.setText(Fmt.text(e.getPhone()));
        List<Organization> list = admin.listOrganizations(e.getId());
        orgs.setText(FormPanel.wrap("<b>Organizations:</b> " + list.stream().map(Organization::getName)
                .collect(Collectors.joining(", "))));
        showMission();
    }

    @Override
    protected void clearForm() {
        name.setText("");
        type.setEnabled(true);
        type.setSelectedIndex(0);
        address.setText("");
        phone.setText("");
        orgs.setText(FormPanel.wrap("Organizations are created automatically for the selected type."));
        showMission();
    }

    private void showMission() {
        EnterpriseType t = (EnterpriseType) type.getSelectedItem();
        if (t != null) {
            mission.setText(FormPanel.wrap("<i>" + Enterprise.create(t).getMission() + "</i>"));
        }
    }

    private void selectNetwork(int id) {
        for (int i = 0; i < network.getItemCount(); i++) {
            if (network.getItemAt(i).getId() == id) {
                network.setSelectedIndex(i);
                return;
            }
        }
    }

    @Override
    protected Enterprise readForm(Enterprise existing) {
        EnterpriseType t = existing == null ? Validation.selected((EnterpriseType) type.getSelectedItem(), "a type")
                : existing.getType();
        Enterprise e = Enterprise.create(t);
        if (existing != null) {
            e.setId(existing.getId());
        }
        Network n = Validation.selected((Network) network.getSelectedItem(), "a network");
        e.setNetworkId(n.getId());
        e.setName(name.getText());
        e.setAddress(address.getText());
        e.setPhone(phone.getText());
        return e;
    }

    @Override
    protected Enterprise persist(Enterprise e) {
        return admin.saveEnterprise(e);
    }

    @Override
    protected void remove(Enterprise e) {
        admin.deleteEnterprise(e);
    }

    @Override
    protected String deleteWarning(Enterprise e) {
        return "\n\nIts organizations, staff accounts, patients/donors, inventory and work requests will also be deleted.";
    }
}
