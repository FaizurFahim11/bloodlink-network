package com.bloodlink.ui.sysadmin;

import com.bloodlink.model.Network;
import com.bloodlink.service.AdminService;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.CrudPanel;
import com.bloodlink.ui.components.FormPanel;
import com.bloodlink.ui.components.ListTableModel;
import java.util.List;
import javax.swing.JTextField;

/** System admin: create / read / update / delete networks. */
public class NetworkPanel extends CrudPanel<Network> {

    private final AdminService admin = new AdminService();
    private final JTextField name = new JTextField();
    private final JTextField city = new JTextField();

    public NetworkPanel(Session session) {
        super(session, "Networks", "Regional networks group the hospitals and blood banks that work together", "Network");
        initialize();
    }

    @Override
    protected void defineColumns(ListTableModel<Network> m) {
        m.column("ID", Network::getId).column("Network", Network::getName).column("City / Region", Network::getCity);
    }

    @Override
    protected void buildForm(FormPanel f) {
        f.add("Network name", name).add("City / region", city);
    }

    @Override
    protected List<Network> loadRows() {
        return admin.listNetworks();
    }

    @Override
    protected void fillForm(Network n) {
        name.setText(n.getName());
        city.setText(n.getCity());
    }

    @Override
    protected void clearForm() {
        name.setText("");
        city.setText("");
    }

    @Override
    protected Network readForm(Network existing) {
        Network n = new Network(name.getText(), city.getText());
        if (existing != null) {
            n.setId(existing.getId());
        }
        return n;
    }

    @Override
    protected Network persist(Network n) {
        return admin.saveNetwork(n);
    }

    @Override
    protected void remove(Network n) {
        admin.deleteNetwork(n);
    }

    @Override
    protected String deleteWarning(Network n) {
        return "\n\nAll enterprises, organizations, users and records in this network will also be deleted.";
    }
}
